package com.jiyu.product.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.jiyu.product.constants.ProductConstants;
import com.jiyu.product.enums.ProductStatus;
import com.jiyu.product.enums.SkuStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

/**
 * 管理端商品与 SKU 的请求、列表和详情 DTO；后台可见库存，用户端仍只见三档库存状态。
 */
public final class AdminProductDtos {
    private static final String MEDIA_URL_PATTERN = "^(?:https?://.+|/api/media/[0-9]+|/media/.+)$";

    private AdminProductDtos() {
    }

    public record ProductListView(Long id, String title, String brand, Long categoryId, String categoryName,
            String coverUrl,
            /**
             * 金额单位：分。
             */
            Long priceMinCents, /**
 * 金额单位：分。
 */
            Long priceMaxCents, Long totalStock, Long skuCount, Integer sales, Integer favoriteCount,
            boolean recommended, ProductStatus status, Long version, Instant createdAt) {
    }

    public record SkuView(Long id, String specLabel, JsonNode spec, /**
 * 金额单位：分。
 */
    Long priceCents, Integer stock, SkuStatus status, Long version) {
    }

    public record ProductDetailView(Long id, String title, String subtitle, String brand, Long categoryId,
            String categoryName, String coverUrl, JsonNode images, String videoUrl, String description, JsonNode params,
            String scenario, Integer sales, Integer favoriteCount, boolean recommended, ProductStatus status,
            Long version, List<SkuView> skus) {
    }

    public record UpdateProductRequest(@NotBlank @Size(max = 64) String title, @Size(max = 128) String subtitle,
            @Size(max = 32) String brand, @NotNull Long categoryId,
            @NotBlank @Pattern(regexp = MEDIA_URL_PATTERN, message = "封面 URL 必须为站内媒体地址或 http(s) 地址") String coverUrl,
            JsonNode images, @Pattern(regexp = MEDIA_URL_PATTERN, message = "视频 URL 必须为站内媒体地址或 http(s) 地址") String videoUrl,
            @Size(max = 20000) String description, JsonNode params, @Size(max = 20000) String scenario,
            @NotNull ProductStatus status, @NotNull Long version) {
    }

    public record RecommendationRequest(@NotNull Boolean recommended, @NotNull Long version) {
    }

    public record UpdateSkuRequest(@NotBlank @Size(max = 64) String specLabel, @NotNull JsonNode spec,
            @NotNull @Min(0) @Max(ProductConstants.MAX_PRICE_CENTS) Long priceCents,
            @NotNull @Min(0) @Max(ProductConstants.MAX_STOCK) Integer stock,
            @NotNull SkuStatus status,
            @NotNull Long version) {
    }
}
