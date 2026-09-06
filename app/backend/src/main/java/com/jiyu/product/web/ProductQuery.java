package com.jiyu.product.web;

import com.jiyu.product.domain.StockLevel;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 商品分页筛选参数。金额单位：分。 */
public record ProductQuery(
    @Min(1) Integer page,
    @Min(1) @Max(50) Integer size,
    Long categoryId,
    @Size(max = 32) String brand,
    @Size(max = 64) String keyword,
    @Min(0) Integer minPriceCents,
    @Min(0) Integer maxPriceCents,
    StockLevel stockLevel,
    @Pattern(regexp = "default|sales|price_asc|price_desc") String sort) {
  public ProductQuery {
    page = page == null ? 1 : page;
    size = size == null ? 12 : size;
    sort = sort == null ? "default" : sort;
  }

  /** 价格下限不能高于上限，避免把无效范围交给数据库解释。 */
  @AssertTrue(message = "价格范围无效")
  public boolean isPriceRangeValid() {
    return minPriceCents == null || maxPriceCents == null || minPriceCents <= maxPriceCents;
  }
}
