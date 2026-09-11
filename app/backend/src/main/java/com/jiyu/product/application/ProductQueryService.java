package com.jiyu.product.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.common.web.PageResult;
import com.jiyu.interaction.application.InteractionService;
import com.jiyu.interaction.domain.FavoriteTargetType;
import com.jiyu.product.domain.ProductConstants;
import com.jiyu.product.domain.ProductStatus;
import com.jiyu.product.domain.SkuStatus;
import com.jiyu.product.domain.StockLevel;
import com.jiyu.product.infrastructure.persistence.CategoryMapper;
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
  private final CategoryMapper categoryMapper;
  private final ObjectMapper objectMapper;
  private final InteractionService interactionService;

  /** 按筛选参数查询上架商品，并在服务端隐藏库存原值。 */
  public PageResult<ProductDtos.ProductListView> page(ProductQuery query, Long currentUserId) {
    var pagination = query.pagination();
    IPage<ProductPageRow> result =
        productMapper.selectPageQuery(new Page<>(pagination.page(), pagination.size()), query);
    var productIds = result.getRecords().stream().map(ProductPageRow::id).toList();
    var favoritedIds =
        interactionService.favoritedIds(currentUserId, FavoriteTargetType.PRODUCT, productIds);
    return new PageResult<>(
        result.getRecords().stream()
            .map(row -> toListView(row, favoritedIds.contains(row.id())))
            .toList(),
        result.getCurrent(),
        result.getSize(),
        result.getTotal());
  }

  /** 查询上架商品详情；下架或不存在统一返回商品不存在业务码。 */
  public ProductDtos.ProductDetailView detail(Long id, Long currentUserId) {
    ProductDO product =
        productMapper.selectOne(
            new LambdaQueryWrapper<ProductDO>()
                .eq(ProductDO::getId, id)
                .eq(ProductDO::getStatus, ProductStatus.ON_SALE.name()));
    if (product == null) throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
    List<ProductSkuDO> skus =
        skuMapper.selectList(
            new LambdaQueryWrapper<ProductSkuDO>()
                .eq(ProductSkuDO::getProductId, id)
                .eq(ProductSkuDO::getStatus, SkuStatus.ENABLED.name())
                .orderByAsc(ProductSkuDO::getId));
    String categoryName = categoryMapper.selectNameById(product.getCategoryId());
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
        skus.stream().map(this::toSkuView).toList(),
        Boolean.TRUE.equals(product.getRecommended()),
        product.getFavoriteCount() == null ? 0 : product.getFavoriteCount(),
        interactionService
            .favoritedIds(currentUserId, FavoriteTargetType.PRODUCT, List.of(id))
            .contains(id));
  }

  private ProductDtos.ProductListView toListView(ProductPageRow row, boolean isFavorited) {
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
        row.createdAt(),
        Boolean.TRUE.equals(row.recommended()),
        row.favoriteCount() == null ? 0 : row.favoriteCount(),
        isFavorited);
  }

  private ProductDtos.ProductSkuView toSkuView(ProductSkuDO sku) {
    StockLevel stockLevel = StockLevel.fromTotal(sku.getStock());
    return new ProductDtos.ProductSkuView(
        sku.getId(),
        sku.getSpecLabel(),
        parseJsonOrEmpty(sku.getSpec()),
        sku.getPriceCents(),
        stockLevel,
        maxBuyQty(stockLevel));
  }

  private int maxBuyQty(StockLevel stockLevel) {
    return switch (stockLevel) {
      case OUT_OF_STOCK -> 0;
      case LOW -> 10;
      case SUFFICIENT -> ProductConstants.MAX_BUY_QTY;
    };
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
