package com.jiyu.cart.projection;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * 购物车列表的内部实时投影，stock 仅供服务层计算状态与可购上限。
 */
public record CartItemRow(Long id, Long skuId, Long productId, String title, String coverUrl, String brand,
        String specLabel, JsonNode spec, Long unitPriceCents, String productStatus, String skuStatus, Integer stock,
        Integer quantity) {
}
