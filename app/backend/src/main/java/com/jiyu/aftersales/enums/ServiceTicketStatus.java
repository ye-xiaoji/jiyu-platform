package com.jiyu.aftersales.enums;

/** 售后工单状态；只做轻量流转，不引入复杂工单编排。 */
public enum ServiceTicketStatus {
    OPEN,
    PROCESSING,
    RESOLVED,
    CLOSED
}
