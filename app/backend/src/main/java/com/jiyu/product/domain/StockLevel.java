package com.jiyu.product.domain;

/**
 * 对外库存级别，不暴露具体库存数。
 */
public enum StockLevel {
    OUT_OF_STOCK,
    LOW,
    SUFFICIENT;

    public static StockLevel fromTotal(long total) {
        return total == 0 ? OUT_OF_STOCK : total <= 10 ? LOW : SUFFICIENT;
    }
}
