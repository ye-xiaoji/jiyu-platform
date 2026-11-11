package com.jiyu.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.fasterxml.jackson.databind.JsonNode;
import com.jiyu.common.persistence.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商品 SKU 数据对象。库存仅在内部查询与计算中使用。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "product_sku", autoResultMap = true)
public class ProductSkuDO extends BaseDO {
    private Long productId;
    private String specLabel;
    @TableField(typeHandler = JacksonTypeHandler.class)
    private JsonNode spec;

    /**
     * 金额单位：分。
     */
    private Long priceCents;

    private Integer stock;
    private String status;
}
