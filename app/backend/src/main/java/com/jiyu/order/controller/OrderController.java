package com.jiyu.order.controller;
import com.jiyu.order.dto.OrderDtos;

import com.jiyu.common.web.ApiResponse;
import com.jiyu.common.web.PageQuery;
import com.jiyu.common.web.PageResult;
import com.jiyu.order.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import com.jiyu.common.security.CurrentUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 当前登录用户的订单、取消与沙箱支付接口。
 */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orderService;

    /**
     * 创建购物车结算或立即购买订单。
     */
    @PostMapping
    public ApiResponse<OrderDtos.OrderDetailView> create(Authentication authentication,
            @Valid @RequestBody OrderDtos.CreateOrderRequest request) {
        return ApiResponse.success(orderService.create(CurrentUser.requireId(authentication), request));
    }

    /**
     * 分页读取当前用户订单，按创建时间倒序。
     */
    @GetMapping
    public ApiResponse<PageResult<OrderDtos.OrderListView>> list(Authentication authentication,
            @Valid @ModelAttribute PageQuery query) {
        return ApiResponse.success(orderService.list(CurrentUser.requireId(authentication), query));
    }

    /**
     * 读取当前用户订单详情。
     */
    @GetMapping("/{id}")
    public ApiResponse<OrderDtos.OrderDetailView> detail(Authentication authentication, @PathVariable Long id) {
        return ApiResponse.success(orderService.detail(CurrentUser.requireId(authentication), id));
    }

    /**
     * 对待支付订单执行沙箱支付。
     */
    @PostMapping("/{id}/pay")
    public ApiResponse<OrderDtos.OrderDetailView> pay(Authentication authentication, @PathVariable Long id,
            @Valid @RequestBody OrderDtos.PayRequest request) {
        return ApiResponse.success(orderService.pay(CurrentUser.requireId(authentication), id, request.mockResult()));
    }

    /**
     * 取消待支付订单并回补已扣库存。
     */
    @PostMapping("/{id}/cancel")
    public ApiResponse<OrderDtos.OrderDetailView> cancel(Authentication authentication, @PathVariable Long id) {
        return ApiResponse.success(orderService.cancel(CurrentUser.requireId(authentication), id));
    }

}
