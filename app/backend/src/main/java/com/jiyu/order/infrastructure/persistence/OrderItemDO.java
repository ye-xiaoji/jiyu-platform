package com.jiyu.order.infrastructure.persistence;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.fasterxml.jackson.databind.JsonNode;
import com.jiyu.common.persistence.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 订单明细快照；订单详情不依赖商品当前名称、规格、价格或封面。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "order_item", autoResultMap = true)
public class OrderItemDO extends BaseDO {
    private Long orderId;
    private Long skuId;
    private Long productId;
    private String titleSnapshot;
    private String coverUrlSnapshot;
    private String specLabelSnapshot;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private JsonNode specSnapshot;

    /**
     * 金额单位：分。
     */
    private Long priceCentsSnapshot;

    private Integer quantity;
}
