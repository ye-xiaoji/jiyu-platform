package com.jiyu.ai.dto;

import java.util.List;
import java.time.Instant;
import com.jiyu.order.enums.OrderStatus;

/**
 * 内部只读工具接口的请求与响应 DTO；仅供 Python AI 服务调用，不对外暴露。
 */
public final class InternalToolDtos {
    private InternalToolDtos() {
    }

    /** 商品候选检索请求；limit 由服务端再收口到 5。 */
    public record ProductSearchRequest(String query, Integer limit, Long categoryId, Long minPriceCents,
            Long maxPriceCents) {
    }

    public record ProductSearchResult(List<ProductItem> items, long total) {
    }

    public record ProductItem(Long id, String title, String brand, String categoryName, Long priceMinCents,
            Long priceMaxCents, String stockLevel, boolean recommended) {
    }

    /** 商品快照；金额单位：分。 */
    public record ProductDetail(Long id, String title, String brand, String categoryName,
            Long minEnabledSkuPriceCents, List<SkuItem> skus) {
    }

    /** 单个 SKU；库存只输出档位，不暴露具体数量。 */
    public record SkuItem(Long id, String specLabel, Long priceCents, String stockLevel, String status) {
    }

    public record ArticleSearchRequest(String query, Integer limit) {
    }

    public record ArticleSearchResult(List<ArticleItem> items) {
    }

    public record ArticleItem(Long id, String title, String summary, String excerpt) {
    }

    public record CartSummary(List<CartItem> items, int itemCount) {
    }

    public record CartItem(Long skuId, Long productId, String title, Integer quantity, String state) {
    }

    /** 当前用户的订单摘要；金额单位为分，不包含联系信息。 */
    public record OrderSummary(Long id, String orderNo, OrderStatus status, Long totalPriceCents,
            Integer itemCount, Instant createdAt) {
    }

    public record OrderSummaryResult(List<OrderSummary> items) {
    }
}
