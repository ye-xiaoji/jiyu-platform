package com.jiyu.product.infrastructure.persistence;

import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyu.common.persistence.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商品分类数据对象。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("product_category")
public class CategoryDO extends BaseDO {
    private String name;
    private Integer sort;
    private String status;
}
