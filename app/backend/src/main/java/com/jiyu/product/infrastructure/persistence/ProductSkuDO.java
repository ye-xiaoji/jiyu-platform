package com.jiyu.product.infrastructure.persistence;

import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyu.common.persistence.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商品 SKU 数据对象。库存仅在内部查询与计算中使用。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("product_sku")
public class ProductSkuDO extends BaseDO {
    private Long productId;
    private String specLabel;
    private String spec;

    /**
     * 金额单位：分。
     */
    private Long priceCents;

    private Integer stock;
    private String status;
}
