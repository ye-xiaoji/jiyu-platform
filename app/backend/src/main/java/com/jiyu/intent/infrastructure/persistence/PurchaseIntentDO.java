package com.jiyu.intent.infrastructure.persistence;

import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyu.common.persistence.BaseDO;
import com.jiyu.intent.domain.PurchaseIntentStatus;
import com.jiyu.intent.domain.PurchaseIntentType;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 购买意愿持久化对象；不保存订单、价格或库存快照。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("purchase_intent")
public class PurchaseIntentDO extends BaseDO {
    private Long userId;
    private Long productId;
    private Long skuId;
    private PurchaseIntentType type;
    private String message;
    private String contact;
    private PurchaseIntentStatus status;
}
