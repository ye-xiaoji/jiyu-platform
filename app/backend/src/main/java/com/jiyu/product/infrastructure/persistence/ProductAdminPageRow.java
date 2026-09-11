package com.jiyu.product.infrastructure.persistence;

import java.time.Instant;

/** 管理端商品分页投影；保留后台编辑所需的状态、推荐标记和库存汇总。 */
public record ProductAdminPageRow(
    Long id,
    String title,
    String brand,
    Long categoryId,
    String categoryName,
    String coverUrl,
    Long priceMinCents,
    Long priceMaxCents,
    Long totalStock,
    Long skuCount,
    Integer sales,
    Integer favoriteCount,
    Boolean recommended,
    String status,
    Long version,
    Instant createdAt) {}
