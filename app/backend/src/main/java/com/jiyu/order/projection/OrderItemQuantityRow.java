package com.jiyu.order.projection;

/** 订单列表批量汇总的明细数量。 */
public record OrderItemQuantityRow(Long orderId, Integer quantity) {}
