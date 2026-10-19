package com.jiyu.admin.infrastructure.persistence;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 管理端概览聚合行；一次查询返回各业务域的数量口径。
 */
@Data
@NoArgsConstructor
public class AdminOverviewRow {
    private long userTotal;
    private long userNormal;
    private long userDisabled;
    private long userUnverified;
    private long productOnSale;
    private long productOffShelf;
    private long productRecommended;
    private long skuTotal;
    private long orderTotal;
    private long orderPendingPayment;
    private long orderPaid;
    private long orderShipped;
    private long orderCompleted;
    private long orderCancelled;
    private long orderPendingProcessing;
    private long intentTotal;
    private long intentPending;
    private long intentContacted;
    private long intentClosed;
    private long intentCanceled;
    private long postTotal;
    private long postVisible;
    private long postHidden;
    private long articleTotal;
    private long articleVisible;
    private long articleHidden;
    private long commentTotal;
    private long commentVisible;
    private long commentHidden;
    private long aiCallToday;
    private long aiCallTotal;
    private long aiSessionTotal;
    private long aiFailedTotal;
}
