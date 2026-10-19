package com.jiyu.intent.domain;

/**
 * 购买意愿状态机；用户撤回后保留 CANCELED 留痕。
 */
public enum PurchaseIntentStatus {
    PENDING,
    CONTACTED,
    CLOSED,
    CANCELED
}
