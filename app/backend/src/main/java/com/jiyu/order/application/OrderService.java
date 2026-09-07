package com.jiyu.order.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jiyu.cart.infrastructure.persistence.CartItemDO;
import com.jiyu.cart.infrastructure.persistence.CartItemMapper;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.common.web.PageQuery;
import com.jiyu.common.web.PageResult;
import com.jiyu.order.domain.MockPaymentResult;
import com.jiyu.order.domain.OrderSource;
import com.jiyu.order.domain.OrderStatus;
import com.jiyu.order.infrastructure.persistence.OrderDO;
import com.jiyu.order.infrastructure.persistence.OrderItemDO;
import com.jiyu.order.infrastructure.persistence.OrderItemMapper;
import com.jiyu.order.infrastructure.persistence.OrderMapper;
import com.jiyu.order.web.OrderDtos;
import com.jiyu.product.domain.ProductStatus;
import com.jiyu.product.domain.SkuStatus;
import com.jiyu.product.infrastructure.persistence.ProductDO;
import com.jiyu.product.infrastructure.persistence.ProductMapper;
import com.jiyu.product.infrastructure.persistence.ProductSkuDO;
import com.jiyu.product.infrastructure.persistence.ProductSkuMapper;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 订单用例编排；负责快照、库存并发、来源消费、幂等和沙箱状态机。 */
@Service
@RequiredArgsConstructor
public class OrderService {
  private static final int ORDER_NO_RETRY_LIMIT = 5;

  private final OrderMapper orderMapper;
  private final OrderItemMapper orderItemMapper;
  private final ProductMapper productMapper;
  private final ProductSkuMapper skuMapper;
  private final CartItemMapper cartItemMapper;
  private final OrderNoGenerator orderNoGenerator;
  private final ObjectMapper objectMapper;

  /**
   * 创建订单并在同一事务中完成库存扣减和来源消费。
   *
   * <p>CART 入口先锁住当前用户购物车并在创建头后删除条目，随后才扣库存；任一校验或乐观锁失败都会回滚全部动作。
   */
  @Transactional
  public OrderDtos.OrderDetailView create(Long userId, OrderDtos.CreateOrderRequest request) {
    OrderDO replay = findByRequest(userId, request.idempotencyKey());
    if (replay != null) return toDetail(replay);

    List<PurchaseLine> lines;
    if (request.source() == OrderSource.CART) {
      List<CartItemDO> cartItems = cartItemMapper.selectForUpdateByUserId(userId);
      replay = findByRequest(userId, request.idempotencyKey());
      if (replay != null) return toDetail(replay);
      if (cartItems.isEmpty()) throw new BizException(ErrorCode.EMPTY_CART);
      lines = cartItems.stream().map(this::toPurchaseLine).toList();
    } else {
      lines = List.of(prepareBuyNowLine(request));
    }
    long totalPriceCents = lines.stream().mapToLong(this::lineTotal).sum();

    OrderDO order = newOrder(userId, request, totalPriceCents);
    boolean inserted = false;
    for (int attempt = 0; attempt < ORDER_NO_RETRY_LIMIT && !inserted; attempt++) {
      order.setOrderNo(orderNoGenerator.next());
      inserted = orderMapper.insertIgnore(order) == 1;
      if (!inserted) {
        replay = findByRequest(userId, request.idempotencyKey());
        if (replay != null) return toDetail(replay);
      }
    }
    if (!inserted) throw new BizException(ErrorCode.INTERNAL_ERROR);

    if (request.source() == OrderSource.CART) consumeCart(userId, lines);
    for (PurchaseLine line : lines) deductStock(line);
    saveItems(order.getId(), lines);
    return toDetail(order);
  }

  /** 分页查询当前用户订单；订单头先按时间倒序，再统计快照明细数量。 */
  @Transactional(readOnly = true)
  public PageResult<OrderDtos.OrderListView> list(Long userId, PageQuery query) {
    IPage<OrderDO> page =
        orderMapper.selectPage(
            new Page<>(query.page(), query.size()),
            new LambdaQueryWrapper<OrderDO>()
                .eq(OrderDO::getUserId, userId)
                .orderByDesc(OrderDO::getCreatedAt));
    List<OrderDtos.OrderListView> items =
        page.getRecords().stream()
            .map(
                order ->
                    new OrderDtos.OrderListView(
                        order.getId(),
                        order.getOrderNo(),
                        order.getStatus(),
                        order.getTotalPriceCents(),
                        itemCount(order.getId()),
                        order.getCreatedAt()))
            .toList();
    return new PageResult<>(items, page.getCurrent(), page.getSize(), page.getTotal());
  }

  /** 订单读取按 userId 限定，避免通过自增 id 探测他人订单。 */
  @Transactional(readOnly = true)
  public OrderDtos.OrderDetailView detail(Long userId, Long orderId) {
    return toDetail(requireOrder(userId, orderId));
  }

  /** 沙箱支付状态机：只有 PENDING_PAYMENT 能转移；失败是可重试的业务失败，不修改订单状态。 */
  @Transactional
  public OrderDtos.OrderDetailView pay(Long userId, Long orderId, MockPaymentResult result) {
    if (result == MockPaymentResult.FAILURE) {
      ensurePending(requireOrder(userId, orderId));
      throw new BizException(ErrorCode.MOCK_PAYMENT_FAILED);
    }
    Instant paidAt = Instant.now();
    if (orderMapper.markPaid(orderId, userId, paidAt) != 1) {
      throwTransitionFailure(userId, orderId);
    }
    return toDetail(requireOrder(userId, orderId));
  }

  /** 取消只能发生在待支付状态；库存回补与状态更新同事务，避免出现订单已取消但库存未恢复。 */
  @Transactional
  public OrderDtos.OrderDetailView cancel(Long userId, Long orderId) {
    if (orderMapper.markCancelled(orderId, userId) != 1) {
      throwTransitionFailure(userId, orderId);
    }
    List<OrderItemDO> items = items(orderId);
    for (OrderItemDO item : items) {
      skuMapper.restoreStock(item.getSkuId(), item.getQuantity());
    }
    return toDetail(requireOrder(userId, orderId));
  }

  private PurchaseLine prepareBuyNowLine(OrderDtos.CreateOrderRequest request) {
    ProductSkuDO sku = skuMapper.selectById(request.skuId());
    if (sku == null) throw new BizException(ErrorCode.SKU_UNAVAILABLE);
    ProductDO product = requireProduct(sku.getProductId());
    ensurePurchasable(product, sku, request.quantity());
    return new PurchaseLine(sku, product, request.quantity());
  }

  private PurchaseLine toPurchaseLine(CartItemDO cartItem) {
    ProductSkuDO sku = skuMapper.selectById(cartItem.getSkuId());
    if (sku == null) throw new BizException(ErrorCode.SKU_UNAVAILABLE);
    ProductDO product = requireProduct(sku.getProductId());
    ensurePurchasable(product, sku, cartItem.getQuantity());
    return new PurchaseLine(sku, product, cartItem.getQuantity());
  }

  private ProductDO requireProduct(Long productId) {
    ProductDO product = productMapper.selectById(productId);
    if (product == null) throw new BizException(ErrorCode.SKU_UNAVAILABLE);
    return product;
  }

  private void ensurePurchasable(ProductDO product, ProductSkuDO sku, Integer quantity) {
    if (!ProductStatus.ON_SALE.name().equals(product.getStatus())
        || !SkuStatus.ENABLED.name().equals(sku.getStatus())) {
      throw new BizException(ErrorCode.SKU_UNAVAILABLE);
    }
    if (quantity == null || quantity < 1 || quantity > 99 || sku.getStock() < quantity) {
      throw new BizException(ErrorCode.INSUFFICIENT_STOCK);
    }
  }

  private OrderDO newOrder(
      Long userId, OrderDtos.CreateOrderRequest request, long totalPriceCents) {
    OrderDO order = new OrderDO();
    order.setUserId(userId);
    order.setStatus(OrderStatus.PENDING_PAYMENT);
    order.setTotalPriceCents(totalPriceCents);
    order.setContactName(request.contactName());
    order.setContactEmail(request.contactEmail());
    order.setRemark(request.remark());
    order.setClientRequestId(request.idempotencyKey());
    return order;
  }

  private void consumeCart(Long userId, List<PurchaseLine> lines) {
    for (PurchaseLine line : lines) {
      cartItemMapper.delete(
          new LambdaQueryWrapper<CartItemDO>()
              .eq(CartItemDO::getUserId, userId)
              .eq(CartItemDO::getSkuId, line.sku().getId()));
    }
  }

  private void deductStock(PurchaseLine line) {
    int affected =
        skuMapper.deductStock(line.sku().getId(), line.sku().getVersion(), line.quantity());
    if (affected == 1) return;
    ProductSkuDO current = skuMapper.selectById(line.sku().getId());
    if (current == null
        || !SkuStatus.ENABLED.name().equals(current.getStatus())
        || current.getStock() < line.quantity()) {
      throw new BizException(ErrorCode.INSUFFICIENT_STOCK);
    }
    throw new BizException(ErrorCode.ORDER_STOCK_CONFLICT);
  }

  private void saveItems(Long orderId, List<PurchaseLine> lines) {
    for (PurchaseLine line : lines) {
      OrderItemDO item = new OrderItemDO();
      item.setOrderId(orderId);
      item.setSkuId(line.sku().getId());
      item.setProductId(line.product().getId());
      item.setTitleSnapshot(line.product().getTitle());
      item.setCoverUrlSnapshot(line.product().getCoverUrl());
      item.setSpecLabelSnapshot(line.sku().getSpecLabel());
      item.setSpecSnapshot(parseSpec(line.sku().getSpec()));
      item.setPriceCentsSnapshot(line.sku().getPriceCents());
      item.setQuantity(line.quantity());
      orderItemMapper.insertSnapshot(item);
    }
  }

  private OrderDO requireOrder(Long userId, Long orderId) {
    OrderDO order =
        orderMapper.selectOne(
            new LambdaQueryWrapper<OrderDO>()
                .eq(OrderDO::getId, orderId)
                .eq(OrderDO::getUserId, userId));
    if (order == null) throw new BizException(ErrorCode.ORDER_NOT_FOUND);
    return order;
  }

  private OrderDO findByRequest(Long userId, String idempotencyKey) {
    return orderMapper.selectOne(
        new LambdaQueryWrapper<OrderDO>()
            .eq(OrderDO::getUserId, userId)
            .eq(OrderDO::getClientRequestId, idempotencyKey)
            .last("LIMIT 1"));
  }

  private void ensurePending(OrderDO order) {
    if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
      throw new BizException(ErrorCode.ORDER_STATE_INVALID);
    }
  }

  private void throwTransitionFailure(Long userId, Long orderId) {
    requireOrder(userId, orderId);
    throw new BizException(ErrorCode.ORDER_STATE_INVALID);
  }

  private int itemCount(Long orderId) {
    return items(orderId).stream().mapToInt(OrderItemDO::getQuantity).sum();
  }

  private List<OrderItemDO> items(Long orderId) {
    return orderItemMapper.selectList(
        new LambdaQueryWrapper<OrderItemDO>()
            .eq(OrderItemDO::getOrderId, orderId)
            .orderByAsc(OrderItemDO::getId));
  }

  private OrderDtos.OrderDetailView toDetail(OrderDO order) {
    return new OrderDtos.OrderDetailView(
        order.getId(),
        order.getOrderNo(),
        order.getStatus(),
        order.getTotalPriceCents(),
        order.getContactName(),
        order.getContactEmail(),
        order.getRemark(),
        order.getPaidAt(),
        order.getCreatedAt(),
        items(order.getId()).stream().map(this::toItemView).toList());
  }

  private OrderDtos.OrderItemView toItemView(OrderItemDO item) {
    return new OrderDtos.OrderItemView(
        item.getSkuId(),
        item.getProductId(),
        item.getTitleSnapshot(),
        item.getCoverUrlSnapshot(),
        item.getSpecLabelSnapshot(),
        item.getSpecSnapshot(),
        item.getPriceCentsSnapshot(),
        item.getQuantity(),
        item.getPriceCentsSnapshot() * item.getQuantity());
  }

  private JsonNode parseSpec(String value) {
    if (value == null || value.isBlank()) return objectMapper.createObjectNode();
    try {
      JsonNode parsed = objectMapper.readTree(value);
      return parsed == null ? objectMapper.createObjectNode() : parsed;
    } catch (Exception exception) {
      return objectMapper.createObjectNode();
    }
  }

  private long lineTotal(PurchaseLine line) {
    return line.sku().getPriceCents() * line.quantity();
  }

  private record PurchaseLine(ProductSkuDO sku, ProductDO product, int quantity) {}
}
