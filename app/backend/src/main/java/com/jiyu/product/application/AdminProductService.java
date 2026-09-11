package com.jiyu.product.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.common.error.RequestValidationException;
import com.jiyu.common.web.PageQuery;
import com.jiyu.common.web.PageResult;
import com.jiyu.product.domain.ProductStatus;
import com.jiyu.product.domain.SkuStatus;
import com.jiyu.product.infrastructure.persistence.CategoryMapper;
import com.jiyu.product.infrastructure.persistence.ProductAdminPageRow;
import com.jiyu.product.infrastructure.persistence.ProductDO;
import com.jiyu.product.infrastructure.persistence.ProductMapper;
import com.jiyu.product.infrastructure.persistence.ProductSkuDO;
import com.jiyu.product.infrastructure.persistence.ProductSkuMapper;
import com.jiyu.product.web.AdminProductDtos;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 管理端商品用例；商品与 SKU 更新都以版本条件落库，不提供删除以保护订单历史。 */
@Service
@RequiredArgsConstructor
public class AdminProductService {
  private final ProductMapper productMapper;
  private final ProductSkuMapper skuMapper;
  private final CategoryMapper categoryMapper;
  private final ObjectMapper objectMapper;

  @Transactional(readOnly = true)
  public PageResult<AdminProductDtos.ProductListView> page(
      PageQuery query, Long categoryId, ProductStatus status, Boolean recommended) {
    IPage<ProductAdminPageRow> page =
        productMapper.selectAdminPageQuery(
            new Page<>(query.page(), query.size()),
            categoryId,
            status == null ? null : status.name(),
            recommended);
    return new PageResult<>(
        page.getRecords().stream().map(this::toListView).toList(),
        page.getCurrent(),
        page.getSize(),
        page.getTotal());
  }

  @Transactional(readOnly = true)
  public AdminProductDtos.ProductDetailView detail(Long id) {
    return toDetail(requireProduct(id));
  }

  @Transactional
  public AdminProductDtos.ProductDetailView update(
      Long id, AdminProductDtos.UpdateProductRequest request) {
    requireProduct(id);
    if (categoryMapper.selectById(request.categoryId()) == null) {
      throw new BizException(ErrorCode.PRODUCT_NOT_FOUND, "商品分类不存在");
    }
    int affected =
        productMapper.updateAdminProduct(
            id,
            request.version(),
            request.title(),
            request.subtitle(),
            request.brand(),
            request.categoryId(),
            request.coverUrl(),
            json(request.images(), objectMapper.createArrayNode()),
            request.videoUrl(),
            request.description(),
            json(request.params(), objectMapper.createObjectNode()),
            request.scenario(),
            request.status().name());
    ensureProductUpdate(affected, id, request.version());
    return detail(id);
  }

  @Transactional
  public AdminProductDtos.ProductDetailView updateRecommendation(
      Long id, AdminProductDtos.RecommendationRequest request) {
    ProductDO current = requireProduct(id);
    if (current.getVersion().equals(request.version())
        && Boolean.TRUE.equals(current.getRecommended()) == request.recommended()) {
      return toDetail(current);
    }
    int affected = productMapper.updateRecommendation(id, request.version(), request.recommended());
    ensureProductUpdate(affected, id, request.version());
    return detail(id);
  }

  @Transactional(readOnly = true)
  public List<AdminProductDtos.SkuView> skus(Long productId) {
    requireProduct(productId);
    return skuMapper
        .selectList(
            new LambdaQueryWrapper<ProductSkuDO>()
                .eq(ProductSkuDO::getProductId, productId)
                .orderByAsc(ProductSkuDO::getId))
        .stream()
        .map(this::toSkuView)
        .toList();
  }

  @Transactional
  public AdminProductDtos.SkuView updateSku(
      Long productId, Long skuId, AdminProductDtos.UpdateSkuRequest request) {
    requireProduct(productId);
    ProductSkuDO current =
        skuMapper.selectOne(
            new LambdaQueryWrapper<ProductSkuDO>()
                .eq(ProductSkuDO::getId, skuId)
                .eq(ProductSkuDO::getProductId, productId));
    if (current == null) throw new BizException(ErrorCode.SKU_UNAVAILABLE);
    int affected =
        skuMapper.updateAdminSku(
            skuId,
            productId,
            request.version(),
            request.specLabel(),
            json(request.spec(), objectMapper.createObjectNode()),
            request.priceCents(),
            request.stock(),
            request.status().name());
    if (affected == 0) {
      ProductSkuDO latest = skuMapper.selectById(skuId);
      if (latest == null || !productId.equals(latest.getProductId())) {
        throw new BizException(ErrorCode.SKU_UNAVAILABLE);
      }
      throw new BizException(ErrorCode.VERSION_CONFLICT);
    }
    return toSkuView(skuMapper.selectById(skuId));
  }

  private ProductDO requireProduct(Long id) {
    ProductDO product = productMapper.selectById(id);
    if (product == null) throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
    return product;
  }

  private void ensureProductUpdate(int affected, Long id, Long version) {
    if (affected == 1) return;
    ProductDO latest = productMapper.selectById(id);
    if (latest == null) throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
    if (!version.equals(latest.getVersion())) throw new BizException(ErrorCode.VERSION_CONFLICT);
    throw new RequestValidationException("商品内容未发生变化");
  }

  private AdminProductDtos.ProductListView toListView(ProductAdminPageRow row) {
    return new AdminProductDtos.ProductListView(
        row.id(),
        row.title(),
        row.brand(),
        row.categoryId(),
        row.categoryName(),
        row.coverUrl(),
        row.priceMinCents(),
        row.priceMaxCents(),
        row.totalStock(),
        row.skuCount(),
        row.sales(),
        row.favoriteCount() == null ? 0 : row.favoriteCount(),
        Boolean.TRUE.equals(row.recommended()),
        ProductStatus.valueOf(row.status()),
        row.version(),
        row.createdAt());
  }

  private AdminProductDtos.ProductDetailView toDetail(ProductDO product) {
    String categoryName = categoryMapper.selectNameById(product.getCategoryId());
    return new AdminProductDtos.ProductDetailView(
        product.getId(),
        product.getTitle(),
        product.getSubtitle(),
        product.getBrand(),
        product.getCategoryId(),
        categoryName,
        product.getCoverUrl(),
        parseJson(product.getImages(), objectMapper.createArrayNode()),
        product.getVideoUrl(),
        product.getDescription(),
        parseJson(product.getParams(), objectMapper.createObjectNode()),
        product.getScenario(),
        product.getSales(),
        product.getFavoriteCount() == null ? 0 : product.getFavoriteCount(),
        Boolean.TRUE.equals(product.getRecommended()),
        ProductStatus.valueOf(product.getStatus()),
        product.getVersion(),
        skuMapper
            .selectList(
                new LambdaQueryWrapper<ProductSkuDO>()
                    .eq(ProductSkuDO::getProductId, product.getId())
                    .orderByAsc(ProductSkuDO::getId))
            .stream()
            .map(this::toSkuView)
            .toList());
  }

  private AdminProductDtos.SkuView toSkuView(ProductSkuDO sku) {
    return new AdminProductDtos.SkuView(
        sku.getId(),
        sku.getSpecLabel(),
        parseJson(sku.getSpec(), objectMapper.createObjectNode()),
        sku.getPriceCents(),
        sku.getStock(),
        SkuStatus.valueOf(sku.getStatus()),
        sku.getVersion());
  }

  private String json(JsonNode value, JsonNode fallback) {
    try {
      return objectMapper.writeValueAsString(value == null ? fallback : value);
    } catch (Exception exception) {
      throw new RequestValidationException("JSON 字段格式不正确");
    }
  }

  private JsonNode parseJson(String value, JsonNode fallback) {
    if (value == null || value.isBlank()) return fallback;
    try {
      JsonNode parsed = objectMapper.readTree(value);
      return parsed == null ? fallback : parsed;
    } catch (Exception exception) {
      return fallback;
    }
  }
}
