package com.jiyu.order.domain;

/** 订单状态；发货与完成状态留给后台订单管理轮扩展。 */
public enum OrderStatus {
  PENDING_PAYMENT,
  PAID,
  CANCELLED
}
