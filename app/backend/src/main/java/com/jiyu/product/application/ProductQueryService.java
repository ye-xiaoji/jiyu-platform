package com.jiyu.product.application;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.product.domain.ProductConstants;
import com.jiyu.product.domain.StockLevel;
import com.jiyu.product.infrastructure.persistence.ProductDO;
import com.jiyu.product.infrastructure.persistence.ProductMapper;
import com.jiyu.product.infrastructure.persistence.ProductPageRow;
import com.jiyu.product.infrastructure.persistence.ProductSkuDO;
import com.jiyu.product.infrastructure.persistence.ProductSkuMapper;
import com.jiyu.product.web.ProductDtos;
import com.jiyu.product.web.ProductQuery;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** 商品目录只读用例。 */
@Service
@RequiredArgsConstructor
public class ProductQueryService {
  private final ProductMapper productMapper;
  private final ProductSkuMapper skuMapper;
  private final ObjectMapper objectMapper;

  /** 按筛选参数查询上架商品，并在服务端隐藏库存原值。 */
  public ProductDtos.ProductPageView page(ProductQuery query) {
    IPage<ProductPageRow> result =
        productMapper.selectPageQuery(new Page<>(query.page(), query.size()), query);
    return new ProductDtos.ProductPageView(
        result.getRecords().stream().map(this::toListView).toList(),
        result.getCurrent(),
        result.getSize(),
        result.getTotal());
  }

  /** 查询上架商品详情；下架或不存在统一返回商品不存在业务码。 */
  public ProductDtos.ProductDetailView detail(Long id) {
    ProductDO product =
        productMapper.selectOne(Wrappers.<ProductDO>query().eq("id", id).eq("status", "ON_SALE"));
    if (product == null) throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
    List<ProductSkuDO> skus =
        skuMapper.selectList(
            Wrappers.<ProductSkuDO>query()
                .eq("product_id", id)
                .eq("status", "ENABLED")
                .orderByAsc("id"));
    String categoryName =
        productMapper
            .selectPageQuery(
                new Page<>(1, 1),
                new ProductQuery(
                    1, 1, product.getCategoryId(), null, null, null, null, null, "default"))
            .getRecords()
            .stream()
            .findFirst()
            .map(ProductPageRow::categoryName)
            .orElse(null);
    return new ProductDtos.ProductDetailView(
        product.getId(),
        product.getTitle(),
        product.getSubtitle(),
        product.getBrand(),
        product.getCategoryId(),
        categoryName,
        product.getCoverUrl(),
        parseJsonOrEmpty(product.getImages()),
        product.getVideoUrl(),
        product.getDescription(),
        parseJsonOrEmpty(product.getParams()),
        product.getScenario(),
        product.getSales(),
        skus.stream().map(this::toSkuView).toList());
  }

  private ProductDtos.ProductListView toListView(ProductPageRow row) {
    return new ProductDtos.ProductListView(
        row.id(),
        row.title(),
        row.subtitle(),
        row.brand(),
        row.categoryId(),
        row.categoryName(),
        row.coverUrl(),
        row.priceMinCents(),
        row.priceMaxCents(),
        StockLevel.fromTotal(row.totalStock()),
        row.sales(),
        row.createdAt());
  }

  private ProductDtos.ProductSkuView toSkuView(ProductSkuDO sku) {
    return new ProductDtos.ProductSkuView(
        sku.getId(),
        sku.getSpecLabel(),
        parseJsonOrEmpty(sku.getSpec()),
        sku.getPriceCents(),
        StockLevel.fromTotal(sku.getStock()),
        Math.min(sku.getStock(), ProductConstants.MAX_BUY_QTY));
  }

  /** JSONB 数据损坏时返回空对象，避免详情接口泄露解析异常或直接变成 500。 */
  private JsonNode parseJsonOrEmpty(String value) {
    if (value == null || value.isBlank()) {
      return objectMapper.createObjectNode();
    }
    try {
      JsonNode parsed = objectMapper.readTree(value);
      return parsed == null ? objectMapper.createObjectNode() : parsed;
    } catch (Exception exception) {
      return objectMapper.createObjectNode();
    }
  }
}
