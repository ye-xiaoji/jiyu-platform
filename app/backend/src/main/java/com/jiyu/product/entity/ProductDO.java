package com.jiyu.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.fasterxml.jackson.databind.JsonNode;
import com.jiyu.common.persistence.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商品 SPU 数据对象。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "product", autoResultMap = true)
public class ProductDO extends BaseDO {
    private String title;
    private String subtitle;
    private String brand;
    private Long categoryId;
    private String coverUrl;
    @TableField(typeHandler = JacksonTypeHandler.class)
    private JsonNode images;
    private String videoUrl;
    private String description;
    @TableField(typeHandler = JacksonTypeHandler.class)
    private JsonNode params;
    private String scenario;
    private Integer sales;
    private Integer favoriteCount;
    private Boolean recommended;
    private String status;
}
