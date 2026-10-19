package com.jiyu.order.infrastructure.persistence;

import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyu.common.persistence.BaseDO;
import com.jiyu.order.domain.OrderStatus;
import java.time.Instant;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 订单头持久化对象；金额字段统一以分保存。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("orders")
public class OrderDO extends BaseDO {
    private Long userId;
    private String orderNo;
    private OrderStatus status;

    /**
     * 金额单位：分。
     */
    private Long totalPriceCents;

    private String contactName;
    private String contactEmail;
    private String remark;
    private String clientRequestId;
    private Instant paidAt;
}
