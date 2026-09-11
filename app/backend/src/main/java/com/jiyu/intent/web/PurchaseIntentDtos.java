package com.jiyu.intent.web;

import com.jiyu.intent.domain.PurchaseIntentStatus;
import com.jiyu.intent.domain.PurchaseIntentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** 购买意愿请求与响应 DTO；用户和后台分别暴露各自需要的字段。 */
public final class PurchaseIntentDtos {
  private PurchaseIntentDtos() {}

  public record CreateRequest(
      @NotNull Long productId,
      Long skuId,
      @NotNull PurchaseIntentType type,
      @NotBlank @Size(max = 500) String message,
      @Size(max = 128) String contact) {}

  public record StatusRequest(@NotNull PurchaseIntentStatus status) {}

  public record UserView(
      Long id,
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

  public record AdminView(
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
}
