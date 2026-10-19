package com.jiyu.cart.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.jiyu.cart.domain.CartItemState;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

/**
 * 购物车接口请求与响应 DTO。
 */
public final class CartDtos {
    private CartDtos() {
    }

    public record AddItemRequest(@NotNull @Positive Long skuId, @NotNull @Positive @Max(99) Integer quantity) {
    }

    public record UpdateItemRequest(@NotNull @Positive @Max(99) Integer quantity) {
    }

    public record CartItemView(Long id, Long skuId, Long productId, String title, String coverUrl, String brand,
            String specLabel, JsonNode spec,
            /**
             * 金额单位：分。
             */
            Long unitPriceCents, Integer quantity, CartItemState state, Integer maxBuyQty,
            /**
             * 金额单位：分；非 AVAILABLE 条目为 0。
             */
            Long subtotalCents) {
    }

    public record CartView(List<CartItemView> items, /**
 * 金额单位：分。
 */
    Long totalPriceCents) {
    }

    public record AddItemView(Integer count) {
    }
}
