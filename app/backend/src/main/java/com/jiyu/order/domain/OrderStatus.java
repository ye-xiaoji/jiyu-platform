package com.jiyu.order.domain;

/**
 * 订单状态；用户侧只能支付或取消待支付订单，发货与完成由管理员推进。
 */
public enum OrderStatus {
    PENDING_PAYMENT,
    PAID,
    CANCELLED,
    SHIPPED,
    COMPLETED
}
