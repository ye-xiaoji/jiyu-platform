package com.jiyu.admin.web;

import com.jiyu.order.domain.OrderStatus;
import java.util.List;

/** 管理端概览响应 DTO；所有卡片数字由同一个接口返回。 */
public final class AdminOverviewDtos {
  private AdminOverviewDtos() {}

  public record Overview(
      Users users,
      Products products,
      Orders orders,
      PurchaseIntents purchaseIntents,
      Content content,
      Ai ai) {}

  public record Users(long total, long normal, long disabled, long unverified) {}

  public record Products(long onSale, long offShelf, long recommended, long skuTotal) {}

  public record Orders(
      long total,
      long pendingPayment,
      long paid,
      long shipped,
      long completed,
      long cancelled,
      long pendingProcessing,
      List<OrderStatus> pendingStatuses) {}

  public record PurchaseIntents(
      long total, long pending, long contacted, long closed, long canceled) {}

  public record Content(
      long postTotal,
      long postVisible,
      long postHidden,
      long articleTotal,
      long articleVisible,
      long articleHidden,
      long commentTotal,
      long commentVisible,
      long commentHidden) {}

  public record Ai(long callToday, long callTotal, long sessionTotal, long failedTotal) {}
}
