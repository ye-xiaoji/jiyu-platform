package com.jiyu.product.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.jiyu.product.constants.ProductConstants;
import com.jiyu.product.mapper.ProductMapper;
import com.jiyu.product.mapper.ProductSkuMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** 商品模块对外的可售快照及原子库存、计数操作；事务由调用用例维护。 */
@Service
@RequiredArgsConstructor
public class ProductAvailabilityService {
    private final ProductMapper productMapper;
    private final ProductSkuMapper skuMapper;

    public record SkuSnapshot(Long id, Long productId, String specLabel, JsonNode spec,
            Long priceCents, Integer stock, String status, Long version) {
    }

    public record ProductSnapshot(Long id, String title, String coverUrl, String status) {
    }

    public SkuSnapshot findSku(Long skuId) {
        var sku = skuMapper.selectById(skuId);
        return sku == null ? null : new SkuSnapshot(sku.getId(), sku.getProductId(), sku.getSpecLabel(),
                sku.getSpec(), sku.getPriceCents(), sku.getStock(), sku.getStatus(), sku.getVersion());
    }

    public ProductSnapshot findProduct(Long productId) {
        var product = productMapper.selectById(productId);
        return product == null ? null : new ProductSnapshot(product.getId(), product.getTitle(),
                product.getCoverUrl(), product.getStatus());
    }

    /** 保留原条件扣减和受影响行数，调用方负责区分库存不足与冲突。 */
    public int deductStock(Long skuId, int quantity) {
        return skuMapper.deductStock(skuId, quantity);
    }

    /** 回补沿用业务库存上限，不另开事务或提前提交。 */
    public int restoreStock(Long skuId, int quantity) {
        return skuMapper.restoreStock(skuId, quantity, ProductConstants.MAX_STOCK);
    }

    public int addSales(Long productId, int quantity) {
        return productMapper.incrementSales(productId, quantity);
    }

    public int incrementFavoriteCount(Long productId) {
        return productMapper.incrementFavoriteCount(productId);
    }

    public int decrementFavoriteCount(Long productId) {
        return productMapper.decrementFavoriteCount(productId);
    }

    public long favoriteCount(Long productId) {
        var product = productMapper.selectById(productId);
        return product == null ? 0 : product.getFavoriteCount();
    }
}
