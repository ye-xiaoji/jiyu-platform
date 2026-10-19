package com.jiyu.cart.infrastructure.persistence;

import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyu.common.persistence.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 购物车持久化对象，只保存用户与 SKU 的关系及数量。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("cart_item")
public class CartItemDO extends BaseDO {
    private Long userId;
    private Long skuId;
    private Integer quantity;
}
