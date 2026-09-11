package com.jiyu.product.infrastructure.persistence;

import java.time.Instant;

/** 商品分页内部聚合投影，totalStock 不得直接映射到外部响应。 */
public record ProductPageRow(
    Long id,
    String title,
    String subtitle,
    String brand,
    Long categoryId,
    String categoryName,
    String coverUrl,
    Long priceMinCents,
    Long priceMaxCents,
    Long totalStock,
    Integer sales,
    Integer favoriteCount,
    Boolean recommended,
    Instant createdAt) {}
