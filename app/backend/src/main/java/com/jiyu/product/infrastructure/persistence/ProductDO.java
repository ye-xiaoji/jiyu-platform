package com.jiyu.product.infrastructure.persistence;

import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyu.common.persistence.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商品 SPU 数据对象。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("product")
public class ProductDO extends BaseDO {
    private String title;
    private String subtitle;
    private String brand;
    private Long categoryId;
    private String coverUrl;
    private String images;
    private String videoUrl;
    private String description;
    private String params;
    private String scenario;
    private Integer sales;
    private Integer favoriteCount;
    private Boolean recommended;
    private String status;
}
