package com.jiyu.admin.application;

import com.jiyu.admin.infrastructure.persistence.AdminOverviewMapper;
import com.jiyu.admin.infrastructure.persistence.AdminOverviewRow;
import com.jiyu.admin.web.AdminOverviewDtos;
import com.jiyu.order.domain.OrderStatus;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 管理端概览查询；待处理订单口径为待支付、已支付、已发货。 */
@Service
@RequiredArgsConstructor
public class AdminOverviewService {
  private static final List<OrderStatus> PENDING_STATUSES =
      List.of(OrderStatus.PENDING_PAYMENT, OrderStatus.PAID, OrderStatus.SHIPPED);

  private final AdminOverviewMapper overviewMapper;

  @Transactional(readOnly = true)
  public AdminOverviewDtos.Overview getOverview() {
    AdminOverviewRow row = overviewMapper.selectOverview();
    return new AdminOverviewDtos.Overview(
        new AdminOverviewDtos.Users(
            row.getUserTotal(),
            row.getUserNormal(),
            row.getUserDisabled(),
            row.getUserUnverified()),
        new AdminOverviewDtos.Products(
            row.getProductOnSale(),
            row.getProductOffShelf(),
            row.getProductRecommended(),
            row.getSkuTotal()),
        new AdminOverviewDtos.Orders(
            row.getOrderTotal(),
            row.getOrderPendingPayment(),
            row.getOrderPaid(),
            row.getOrderShipped(),
            row.getOrderCompleted(),
            row.getOrderCancelled(),
            row.getOrderPendingProcessing(),
            PENDING_STATUSES),
        new AdminOverviewDtos.PurchaseIntents(
            row.getIntentTotal(),
            row.getIntentPending(),
            row.getIntentContacted(),
            row.getIntentClosed(),
            row.getIntentCanceled()),
        new AdminOverviewDtos.Content(
            row.getPostTotal(),
            row.getPostVisible(),
            row.getPostHidden(),
            row.getArticleTotal(),
            row.getArticleVisible(),
            row.getArticleHidden(),
            row.getCommentTotal(),
            row.getCommentVisible(),
            row.getCommentHidden()),
        new AdminOverviewDtos.Ai(
            row.getAiCallToday(),
            row.getAiCallTotal(),
            row.getAiSessionTotal(),
            row.getAiFailedTotal()));
  }
}
