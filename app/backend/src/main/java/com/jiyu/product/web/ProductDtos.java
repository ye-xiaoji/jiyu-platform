package com.jiyu.product.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.jiyu.product.domain.StockLevel;
import java.time.Instant;
import java.util.List;

/** 商品目录接口响应 DTO。 */
public final class ProductDtos {
  private ProductDtos() {}

  public record CategoryView(Long id, String name, Integer sort) {}

  public record ProductListView(
      Long id,
      String title,
      String subtitle,
      String brand,
      Long categoryId,
      String categoryName,
      String coverUrl,
      Long priceMinCents,
      Long priceMaxCents,
      StockLevel stockLevel,
      Integer sales,
      Instant createdAt,
      boolean recommended,
      int favoriteCount,
      boolean isFavorited) {}

  public record ProductSkuView(
      Long id,
      String specLabel,
      JsonNode spec,
      Long priceCents,
      StockLevel stockLevel,
      Integer maxBuyQty) {}

  public record ProductDetailView(
      Long id,
      String title,
      String subtitle,
      String brand,
      Long categoryId,
      String categoryName,
      String coverUrl,
      JsonNode images,
      String videoUrl,
      String description,
      JsonNode params,
      String scenario,
      Integer sales,
      List<ProductSkuView> skus,
      boolean recommended,
      int favoriteCount,
      boolean isFavorited) {}
}
