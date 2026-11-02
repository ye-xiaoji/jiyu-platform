package com.jiyu.order.controller;
import com.jiyu.order.dto.OrderDtos;

import com.jiyu.common.web.ApiResponse;
import com.jiyu.common.web.PageQuery;
import com.jiyu.common.web.PageResult;
import com.jiyu.order.service.OrderService;
import com.jiyu.order.enums.OrderStatus;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理员订单查询与履约状态推进接口；权限由方法级安全注解最终裁决。
 */
@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
public class AdminOrderController {
    private final OrderService orderService;

    /**
     * 查询全量订单，可按订单状态筛选。
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResult<OrderDtos.AdminOrderListView>> list(@Valid @ModelAttribute PageQuery query,
            @RequestParam(required = false) OrderStatus status) {
        return ApiResponse.success(orderService.adminList(query, status));
    }

    /**
     * 查询任意用户订单详情。
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<OrderDtos.AdminOrderDetailView> detail(@PathVariable Long id) {
        return ApiResponse.success(orderService.adminDetail(id));
    }

    /**
     * 将已支付订单推进为已发货。
     */
    @PostMapping("/{id}/ship")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<OrderDtos.AdminOrderDetailView> ship(@PathVariable Long id) {
        return ApiResponse.success(orderService.ship(id));
    }

    /**
     * 将已发货订单推进为已完成。
     */
    @PostMapping("/{id}/complete")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<OrderDtos.AdminOrderDetailView> complete(@PathVariable Long id) {
        return ApiResponse.success(orderService.complete(id));
    }
}
