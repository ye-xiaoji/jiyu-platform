package com.jiyu.order.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyu.cart.entity.CartItemDO;
import com.jiyu.cart.mapper.CartItemMapper;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.common.web.PageQuery;
import com.jiyu.common.web.PageResult;
import com.jiyu.order.enums.MockPaymentResult;
import com.jiyu.order.enums.OrderSource;
import com.jiyu.order.enums.OrderStatus;
import com.jiyu.order.entity.OrderDO;
import com.jiyu.order.entity.OrderItemDO;
import com.jiyu.order.mapper.OrderItemMapper;
import com.jiyu.order.mapper.OrderMapper;
import com.jiyu.order.dto.OrderDtos;
import com.jiyu.product.enums.ProductStatus;
import com.jiyu.product.enums.SkuStatus;
import com.jiyu.product.entity.ProductDO;
import com.jiyu.product.mapper.ProductMapper;
import com.jiyu.product.entity.ProductSkuDO;
import com.jiyu.product.mapper.ProductSkuMapper;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import com.jiyu.product.constants.ProductConstants;
import org.springframework.transaction.support.TransactionTemplate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 订单用例编排；负责快照、库存并发、来源消费、幂等和沙箱状态机。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {
    private static final int ORDER_NO_RETRY_LIMIT = 5;
    private static final int EXPIRED_ORDER_BATCH_SIZE = 100;

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final ProductMapper productMapper;
    private final ProductSkuMapper skuMapper;
    private final CartItemMapper cartItemMapper;
    private final OrderNoGenerator orderNoGenerator;
    private final TransactionTemplate transactionTemplate;

    @Value("${jiyu.order.pending-expire-minutes:30}")
    private long pendingExpireMinutes;

    /**
     * 创建订单并在同一事务中完成库存扣减和来源消费。
     *
     * <p>CART 入口先锁住当前用户购物车并在创建头后删除条目，随后才扣库存；任一校验或乐观锁失败都会回滚全部动作。
     */
    @Transactional
    public OrderDtos.OrderDetailView create(Long userId, OrderDtos.CreateOrderRequest request) {
        OrderDO replay = findByRequest(userId, request.idempotencyKey());
        if (replay != null)
            return toDetail(replay);

        List<PurchaseLine> lines;
        if (request.source() == OrderSource.CART) {
            List<CartItemDO> cartItems = cartItemMapper.selectForUpdateByUserId(userId);
            replay = findByRequest(userId, request.idempotencyKey());
            if (replay != null)
                return toDetail(replay);
            if (cartItems.isEmpty())
                throw new BizException(ErrorCode.EMPTY_CART);
            lines = cartItems.stream().map(this::toPurchaseLine).toList();
        } else {
            lines = List.of(prepareBuyNowLine(request));
        }
        long totalPriceCents = 0;
        for (PurchaseLine line : lines)
            totalPriceCents = addAmount(totalPriceCents, lineTotal(line));

        OrderDO order = newOrder(userId, request, totalPriceCents);
        boolean inserted = false;
        for (int attempt = 0; attempt < ORDER_NO_RETRY_LIMIT && !inserted; attempt++) {
            order.setOrderNo(orderNoGenerator.next());
            inserted = orderMapper.insertIgnore(order) == 1;
            if (!inserted) {
                replay = findByRequest(userId, request.idempotencyKey());
                if (replay != null)
                    return toDetail(replay);
            }
        }
        if (!inserted)
            throw new BizException(ErrorCode.INTERNAL_ERROR);

        if (request.source() == OrderSource.CART)
            consumeCart(userId, lines);
        for (PurchaseLine line : lines)
            deductStock(line);
        saveItems(order.getId(), lines);
        return toDetail(order);
    }

    /**
     * 分页查询当前用户订单；订单头先按时间倒序，再统计快照明细数量。
     */
    @Transactional(readOnly = true)
    public PageResult<OrderDtos.OrderListView> list(Long userId, PageQuery query) {
        IPage<OrderDO> page = orderMapper.selectPage(new Page<>(query.page(), query.size()),
                new LambdaQueryWrapper<OrderDO>().eq(OrderDO::getUserId, userId).orderByDesc(OrderDO::getCreatedAt));
        Map<Long, Integer> counts = itemCounts(page.getRecords());
        List<OrderDtos.OrderListView> items = page
                .getRecords().stream().map(order -> new OrderDtos.OrderListView(order.getId(), order.getOrderNo(),
                        order.getStatus(), order.getTotalPriceCents(), counts.getOrDefault(order.getId(), 0), order.getCreatedAt()))
                .toList();
        return new PageResult<>(items, page.getCurrent(), page.getSize(), page.getTotal());
    }

    /**
     * 订单读取按 userId 限定，避免通过自增 id 探测他人订单。
     */
    @Transactional(readOnly = true)
    public OrderDtos.OrderDetailView detail(Long userId, Long orderId) {
        return toDetail(requireOrder(userId, orderId));
    }

    /**
     * 沙箱支付状态机：只有 PENDING_PAYMENT 能转移；失败是可重试的业务失败，不修改订单状态。
     */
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
        for (OrderItemDO item : items(orderId)) {
            if (productMapper.incrementSales(item.getProductId(), item.getQuantity()) != 1)
                throw new BizException(ErrorCode.INTERNAL_ERROR, "商品销量更新失败");
        }
        return toDetail(requireOrder(userId, orderId));
    }

    /**
     * 取消只能发生在待支付状态；库存回补与状态更新同事务，避免出现订单已取消但库存未恢复。
     */
    @Transactional
    public OrderDtos.OrderDetailView cancel(Long userId, Long orderId) {
        requireOrder(userId, orderId);
        if (!cancelAndRestore(orderId)) {
            throwTransitionFailure(userId, orderId);
        }
        return toDetail(requireOrder(userId, orderId));
    }

    /**
     * 管理员分页查询全量订单；状态筛选只作用于查询，不改变用户侧订单查询。
     */
    @Transactional(readOnly = true)
    public PageResult<OrderDtos.AdminOrderListView> adminList(PageQuery query, OrderStatus status) {
        var wrapper = new LambdaQueryWrapper<OrderDO>().eq(status != null, OrderDO::getStatus, status)
                .orderByDesc(OrderDO::getCreatedAt);
        IPage<OrderDO> page = orderMapper.selectPage(new Page<>(query.page(), query.size()), wrapper);
        Map<Long, Integer> counts = itemCounts(page.getRecords());
        List<OrderDtos.AdminOrderListView> items = page.getRecords().stream()
                .map(order -> new OrderDtos.AdminOrderListView(order.getId(), order.getUserId(), order.getOrderNo(),
                        order.getStatus(), order.getTotalPriceCents(), counts.getOrDefault(order.getId(), 0), order.getCreatedAt()))
                .toList();
        return new PageResult<>(items, page.getCurrent(), page.getSize(), page.getTotal());
    }

    /**
     * 管理员读取任意用户订单详情，仍只返回订单快照。
     */
    @Transactional(readOnly = true)
    public OrderDtos.AdminOrderDetailView adminDetail(Long orderId) {
        return toAdminDetail(requireAnyOrder(orderId));
    }

    /**
     * 管理员仅能把已支付订单推进为已发货。
     */
    @Transactional
    public OrderDtos.AdminOrderDetailView ship(Long orderId) {
        if (orderMapper.markShipped(orderId) != 1)
            throwAdminTransitionFailure(orderId);
        return adminDetail(orderId);
    }

    /**
     * 管理员仅能把已发货订单推进为已完成。
     */
    @Transactional
    public OrderDtos.AdminOrderDetailView complete(Long orderId) {
        if (orderMapper.markCompleted(orderId) != 1)
            throwAdminTransitionFailure(orderId);
        return adminDetail(orderId);
    }

    /**
     * 扫描并取消过期未支付订单。
     *
     * <p>扫描不持有批量长事务；逐单提交，多实例仍由条件更新保证仅回补一次。
     */
    @Scheduled(fixedDelay = 60_000)
    public void cancelExpiredOrders() {
        Instant cutoff = Instant.now().minus(pendingExpireMinutes, ChronoUnit.MINUTES);
        List<OrderDO> expiredOrders = orderMapper.selectList(new LambdaQueryWrapper<OrderDO>()
                .eq(OrderDO::getStatus, OrderStatus.PENDING_PAYMENT).lt(OrderDO::getCreatedAt, cutoff)
                .orderByAsc(OrderDO::getCreatedAt).last("LIMIT " + EXPIRED_ORDER_BATCH_SIZE));
        for (OrderDO order : expiredOrders) {
            try {
                transactionTemplate.executeWithoutResult(status -> cancelAndRestore(order.getId()));
            } catch (RuntimeException exception) {
                // 单笔失败留待重试；原始异常消息和堆栈可能携带联系方式，只记录类型摘要。
                log.warn("过期订单取消失败，orderId={}，异常类型={}", order.getId(), exception.getClass().getSimpleName());
            }
        }
    }

    /**
     * 条件取消成功后才回补库存；返回 false 表示订单已被其他状态迁移抢先处理。
     */
    @Transactional
    public boolean cancelAndRestore(Long orderId) {
        OrderDO order = orderMapper.selectById(orderId);
        if (order == null || orderMapper.markCancelled(orderId, order.getUserId()) != 1)
            return false;
        for (OrderItemDO item : items(orderId)) {
            skuMapper.restoreStock(item.getSkuId(), item.getQuantity(), ProductConstants.MAX_STOCK);
        }
        return true;
    }

    private PurchaseLine prepareBuyNowLine(OrderDtos.CreateOrderRequest request) {
        ProductSkuDO sku = skuMapper.selectById(request.skuId());
        if (sku == null)
            throw new BizException(ErrorCode.SKU_UNAVAILABLE);
        ProductDO product = requireProduct(sku.getProductId());
        ensurePurchasable(product, sku, request.quantity());
        return new PurchaseLine(sku, product, request.quantity());
    }

    private PurchaseLine toPurchaseLine(CartItemDO cartItem) {
        ProductSkuDO sku = skuMapper.selectById(cartItem.getSkuId());
        if (sku == null)
            throw new BizException(ErrorCode.SKU_UNAVAILABLE);
        ProductDO product = requireProduct(sku.getProductId());
        ensurePurchasable(product, sku, cartItem.getQuantity());
        return new PurchaseLine(sku, product, cartItem.getQuantity());
    }

    private ProductDO requireProduct(Long productId) {
        ProductDO product = productMapper.selectById(productId);
        if (product == null)
            throw new BizException(ErrorCode.SKU_UNAVAILABLE);
        return product;
    }

    private void ensurePurchasable(ProductDO product, ProductSkuDO sku, Integer quantity) {
        if (!ProductStatus.ON_SALE.name().equals(product.getStatus())
                || !SkuStatus.ENABLED.name().equals(sku.getStatus())) {
            throw new BizException(ErrorCode.SKU_UNAVAILABLE);
        }
        if (quantity == null || quantity < 1 || quantity > ProductConstants.MAX_BUY_QTY || sku.getStock() < quantity) {
            throw new BizException(ErrorCode.INSUFFICIENT_STOCK);
        }
    }

    private OrderDO newOrder(Long userId, OrderDtos.CreateOrderRequest request, long totalPriceCents) {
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
            cartItemMapper.delete(new LambdaQueryWrapper<CartItemDO>().eq(CartItemDO::getUserId, userId)
                    .eq(CartItemDO::getSkuId, line.sku().getId()));
        }
    }

    private void deductStock(PurchaseLine line) {
        int affected = skuMapper.deductStock(line.sku().getId(), line.quantity());
        if (affected == 1)
            return;
        ProductSkuDO current = skuMapper.selectById(line.sku().getId());
        if (current == null || !SkuStatus.ENABLED.name().equals(current.getStatus())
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
            item.setSpecSnapshot(line.sku().getSpec());
            item.setPriceCentsSnapshot(line.sku().getPriceCents());
            item.setQuantity(line.quantity());
            orderItemMapper.insertSnapshot(item);
        }
    }

    private OrderDO requireOrder(Long userId, Long orderId) {
        OrderDO order = orderMapper.selectOne(
                new LambdaQueryWrapper<OrderDO>().eq(OrderDO::getId, orderId).eq(OrderDO::getUserId, userId));
        if (order == null)
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        return order;
    }

    private OrderDO requireAnyOrder(Long orderId) {
        OrderDO order = orderMapper.selectById(orderId);
        if (order == null)
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        return order;
    }

    private OrderDO findByRequest(Long userId, String idempotencyKey) {
        return orderMapper.selectOne(new LambdaQueryWrapper<OrderDO>().eq(OrderDO::getUserId, userId)
                .eq(OrderDO::getClientRequestId, idempotencyKey).last("LIMIT 1"));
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

    private void throwAdminTransitionFailure(Long orderId) {
        requireAnyOrder(orderId);
        throw new BizException(ErrorCode.ORDER_STATE_INVALID);
    }

    private Map<Long, Integer> itemCounts(List<OrderDO> orders) {
        if (orders.isEmpty())
            return Map.of();
        return orderItemMapper.sumQuantities(orders.stream().map(OrderDO::getId).toList()).stream()
                .collect(Collectors.toMap(row -> row.orderId(), row -> row.quantity()));
    }

    private List<OrderItemDO> items(Long orderId) {
        return orderItemMapper.selectList(new LambdaQueryWrapper<OrderItemDO>().eq(OrderItemDO::getOrderId, orderId)
                .orderByAsc(OrderItemDO::getId));
    }

    private OrderDtos.OrderDetailView toDetail(OrderDO order) {
        return new OrderDtos.OrderDetailView(order.getId(), order.getOrderNo(), order.getStatus(),
                order.getTotalPriceCents(), order.getContactName(), order.getContactEmail(), order.getRemark(),
                order.getPaidAt(), order.getCreatedAt(), items(order.getId()).stream().map(this::toItemView).toList());
    }

    private OrderDtos.AdminOrderDetailView toAdminDetail(OrderDO order) {
        return new OrderDtos.AdminOrderDetailView(order.getId(), order.getUserId(), order.getOrderNo(),
                order.getStatus(), order.getTotalPriceCents(), order.getContactName(), order.getContactEmail(),
                order.getRemark(), order.getPaidAt(), order.getCreatedAt(),
                items(order.getId()).stream().map(this::toItemView).toList());
    }

    private OrderDtos.OrderItemView toItemView(OrderItemDO item) {
        return new OrderDtos.OrderItemView(item.getSkuId(), item.getProductId(), item.getTitleSnapshot(),
                item.getCoverUrlSnapshot(), item.getSpecLabelSnapshot(), item.getSpecSnapshot(),
                item.getPriceCentsSnapshot(), item.getQuantity(),
                lineTotal(item.getPriceCentsSnapshot(), item.getQuantity()));
    }


    private long lineTotal(PurchaseLine line) {
        try {
            return Math.multiplyExact(line.sku().getPriceCents(), (long) line.quantity());
        } catch (ArithmeticException exception) {
            throw new BizException(ErrorCode.ORDER_AMOUNT_INVALID);
        }
    }

    private long lineTotal(Long priceCents, Integer quantity) {
        try {
            return Math.multiplyExact(priceCents, quantity.longValue());
        } catch (ArithmeticException exception) {
            throw new BizException(ErrorCode.ORDER_AMOUNT_INVALID);
        }
    }

    private long addAmount(long left, long right) {
        try {
            return Math.addExact(left, right);
        } catch (ArithmeticException exception) {
            throw new BizException(ErrorCode.ORDER_AMOUNT_INVALID);
        }
    }

    private record PurchaseLine(ProductSkuDO sku, ProductDO product, int quantity) {
    }
}
