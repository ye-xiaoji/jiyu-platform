package com.jiyu.order.web;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.JsonNode;
import com.jiyu.order.domain.MockPaymentResult;
import com.jiyu.order.domain.OrderSource;
import com.jiyu.order.domain.OrderStatus;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

/** 订单接口请求与响应 DTO。 */
public final class OrderDtos {
  private OrderDtos() {}

  public record CreateOrderRequest(
      @NotNull OrderSource source,
      @Positive Long skuId,
      @Min(1) @Max(99) Integer quantity,
      @NotBlank @Size(min = 8, max = 64) String idempotencyKey,
      @NotBlank @Size(max = 32) String contactName,
      @NotBlank @Email @Size(max = 128) String contactEmail,
      @Size(max = 255) String remark) {
    @JsonIgnore
    @AssertTrue(message = "立即购买必须提供 SKU 和数量")
    public boolean hasSourceArguments() {
      return source == OrderSource.CART || (skuId != null && quantity != null);
    }
  }

  public record PayRequest(@NotNull MockPaymentResult mockResult) {}

  public record OrderListView(
      Long id,
      String orderNo,
      OrderStatus status,
      /** 金额单位：分。 */
      Long totalPriceCents,
      Integer itemCount,
      Instant createdAt) {}

  public record AdminOrderListView(
      Long id,
      Long userId,
      String orderNo,
      OrderStatus status,
      /** 金额单位：分。 */
      Long totalPriceCents,
      Integer itemCount,
      Instant createdAt) {}

  public record OrderDetailView(
      Long id,
      String orderNo,
      OrderStatus status,
      /** 金额单位：分。 */
      Long totalPriceCents,
      String contactName,
      String contactEmail,
      String remark,
      Instant paidAt,
      Instant createdAt,
      List<OrderItemView> items) {}

  public record AdminOrderDetailView(
      Long id,
      Long userId,
      String orderNo,
      OrderStatus status,
      /** 金额单位：分。 */
      Long totalPriceCents,
      String contactName,
      String contactEmail,
      String remark,
      Instant paidAt,
      Instant createdAt,
      List<OrderItemView> items) {}

  public record OrderItemView(
      Long skuId,
      Long productId,
      String title,
      String coverUrl,
      String specLabel,
      JsonNode spec,
      /** 金额单位：分。 */
      Long priceCents,
      Integer quantity,
      /** 金额单位：分。 */
      Long subtotalCents) {}
}
