package com.jiyu.intent.infrastructure.persistence;

import com.jiyu.intent.domain.PurchaseIntentStatus;
import com.jiyu.intent.domain.PurchaseIntentType;
import java.time.Instant;

/** 购买意愿列表投影，分别服务个人中心与管理后台，避免额外逐行查询。 */
public record PurchaseIntentPageRow(
    Long id,
    Long userId,
    String username,
    String nickname,
    String email,
    Long productId,
    String productTitle,
    Long skuId,
    PurchaseIntentType type,
    String message,
    String contact,
    PurchaseIntentStatus status,
    Long version,
    Instant createdAt,
    Instant updatedAt) {}
