package com.jiyu.cart.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jiyu.cart.enums.CartItemState;
import com.jiyu.cart.entity.CartItemDO;
import com.jiyu.cart.mapper.CartItemMapper;
import com.jiyu.cart.projection.CartItemRow;
import com.jiyu.cart.dto.CartDtos;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.product.constants.ProductConstants;
import com.jiyu.product.service.ProductAvailabilityService;
import com.jiyu.product.service.ProductAvailabilityService.SkuSnapshot;
import com.jiyu.product.service.ProductAvailabilityService.ProductSnapshot;
import com.jiyu.product.enums.ProductStatus;
import com.jiyu.product.enums.SkuStatus;
import com.jiyu.product.enums.StockLevel;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 购物车用例编排；商品状态、价格和库存每次从商品域实时读取。
 */
@Service
@RequiredArgsConstructor
public class CartService {
    private final ProductAvailabilityService productAvailabilityService;
    private final CartItemMapper cartItemMapper;

    /**
     * 读取当前用户的购物车，失效条目保留并以状态标记。
     */
    @Transactional(readOnly = true)
    public CartDtos.CartView list(Long userId) {
        List<CartDtos.CartItemView> items = cartItemMapper.selectRowsByUserId(userId).stream().map(this::toView)
                .toList();
        long total = 0;
        for (CartDtos.CartItemView item : items)
            total = addAmount(total, item.subtotalCents());
        return new CartDtos.CartView(items, total);
    }

    /**
     * 加购 SKU；同一用户与 SKU 合并数量，不能结算或扣减库存。
     */
    @Transactional
    public CartDtos.AddItemView add(Long userId, Long skuId, int quantity) {
        SkuSnapshot sku = requireSku(skuId);
        ProductSnapshot product = requireProduct(sku.productId());
        ensurePurchasable(product, sku);
        int maxQuantity = Math.min(sku.stock(), ProductConstants.MAX_BUY_QTY);
        ensureQuantity(quantity, maxQuantity);
        int updated = cartItemMapper.incrementQuantity(userId, skuId, quantity, maxQuantity);
        if (updated == 0) {
            int inserted = cartItemMapper.insertIgnore(userId, skuId, quantity);
            if (inserted == 0)
                updated = cartItemMapper.incrementQuantity(userId, skuId, quantity, maxQuantity);
            if (inserted == 0 && updated == 0)
                throw new BizException(ErrorCode.INSUFFICIENT_STOCK,
                        "库存不足，当前最多可购 " + maxQuantity + " 件");
        }
        return new CartDtos.AddItemView(count(userId));
    }

    /**
     * 直接设置当前用户条目数量，不接受他人条目。
     */
    @Transactional
    public void update(Long userId, Long itemId, int quantity) {
        CartItemDO item = requireItem(userId, itemId);
        SkuSnapshot sku = requireSku(item.getSkuId());
        ProductSnapshot product = requireProduct(sku.productId());
        ensurePurchasable(product, sku);
        ensureQuantity(quantity, Math.min(sku.stock(), ProductConstants.MAX_BUY_QTY));
        item.setQuantity(quantity);
        if (cartItemMapper.updateById(item) != 1)
            throw new BizException(ErrorCode.VERSION_CONFLICT);
    }

    /**
     * 删除当前用户条目；不存在时保持幂等成功。
     */
    @Transactional
    public void remove(Long userId, Long itemId) {
        CartItemDO existing = cartItemMapper.selectById(itemId);
        if (existing != null && !userId.equals(existing.getUserId())) {
            throw new BizException(ErrorCode.CART_ITEM_NOT_FOUND);
        }
        cartItemMapper.delete(
                new LambdaQueryWrapper<CartItemDO>().eq(CartItemDO::getId, itemId).eq(CartItemDO::getUserId, userId));
    }

    /**
     * 清空当前用户购物车。
     */
    @Transactional
    public void clear(Long userId) {
        cartItemMapper.delete(new LambdaQueryWrapper<CartItemDO>().eq(CartItemDO::getUserId, userId));
    }

    private int count(Long userId) {
        return cartItemMapper.selectList(new LambdaQueryWrapper<CartItemDO>().eq(CartItemDO::getUserId, userId))
                .stream().mapToInt(CartItemDO::getQuantity).sum();
    }

    private CartItemDO requireItem(Long userId, Long itemId) {
        CartItemDO item = cartItemMapper.selectOne(
                new LambdaQueryWrapper<CartItemDO>().eq(CartItemDO::getId, itemId).eq(CartItemDO::getUserId, userId));
        if (item == null)
            throw new BizException(ErrorCode.CART_ITEM_NOT_FOUND);
        return item;
    }

    private SkuSnapshot requireSku(Long skuId) {
        SkuSnapshot sku = productAvailabilityService.findSku(skuId);
        if (sku == null)
            throw new BizException(ErrorCode.SKU_UNAVAILABLE);
        return sku;
    }

    private ProductSnapshot requireProduct(Long productId) {
        ProductSnapshot product = productAvailabilityService.findProduct(productId);
        if (product == null)
            throw new BizException(ErrorCode.SKU_UNAVAILABLE);
        return product;
    }

    private void ensurePurchasable(ProductSnapshot product, SkuSnapshot sku) {
        if (!ProductStatus.ON_SALE.name().equals(product.status())
                || !SkuStatus.ENABLED.name().equals(sku.status())) {
            throw new BizException(ErrorCode.SKU_UNAVAILABLE);
        }
    }

    private void ensureQuantity(int quantity, int maxBuyQty) {
        if (quantity < 1 || quantity > maxBuyQty) {
            throw new BizException(ErrorCode.INSUFFICIENT_STOCK, "库存不足，当前最多可购 " + maxBuyQty + " 件");
        }
    }

    private CartDtos.CartItemView toView(CartItemRow row) {
        CartItemState state = stateOf(row);
        int maxBuyQty = state == CartItemState.AVAILABLE ? maxBuyQty(StockLevel.fromTotal(row.stock())) : 0;
        long subtotal = state == CartItemState.AVAILABLE ? multiplyAmount(row.unitPriceCents(), row.quantity()) : 0;
        return new CartDtos.CartItemView(row.id(), row.skuId(), row.productId(), row.title(), row.coverUrl(),
                row.brand(), row.specLabel(), row.spec() == null ? com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode() : row.spec(), row.unitPriceCents(), row.quantity(), state,
                maxBuyQty, subtotal);
    }

    private CartItemState stateOf(CartItemRow row) {
        if (!ProductStatus.ON_SALE.name().equals(row.productStatus()))
            return CartItemState.PRODUCT_OFF_SHELF;
        if (!SkuStatus.ENABLED.name().equals(row.skuStatus()))
            return CartItemState.SKU_DISABLED;
        if (row.stock() <= 0)
            return CartItemState.OUT_OF_STOCK;
        return CartItemState.AVAILABLE;
    }

    private int maxBuyQty(StockLevel stockLevel) {
        return switch (stockLevel) {
        case OUT_OF_STOCK -> 0;
        case LOW -> 10;
        case SUFFICIENT -> ProductConstants.MAX_BUY_QTY;
        };
    }

    private long multiplyAmount(Long priceCents, Integer quantity) {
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

}
