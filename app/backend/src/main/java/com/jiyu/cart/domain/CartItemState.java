package com.jiyu.cart.domain;

/**
 * 购物车条目的实时可用状态，不暴露商品库存原值。
 */
public enum CartItemState {
    AVAILABLE,
    PRODUCT_OFF_SHELF,
    SKU_DISABLED,
    OUT_OF_STOCK
}
