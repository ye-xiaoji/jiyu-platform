package com.jiyu.product.constants;

/**
 * 商品域固定业务上限。
 */
public final class ProductConstants {
    public static final int MAX_BUY_QTY = 99;
    /** 管理端允许录入的单价上限，单位为分（人民币 1 亿元）。 */
    public static final long MAX_PRICE_CENTS = 10_000_000_000L;
    /** 库存列为 PostgreSQL INT；限制业务录入规模，避免无意义的超大库存。 */
    public static final int MAX_STOCK = 10_000_000;

    private ProductConstants() {
    }
}
