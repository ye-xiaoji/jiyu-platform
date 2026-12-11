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
     * <p>
     * 来源为 CART 时锁住当前用户购物车并在写头后清空条目，为立即购买时必须同时提供 skuId 与
     * quantity。幂等键在用户维度唯一，重复提交直接返回首次创建的订单。库存扣减、购物车消费与
     * 明细写入同事务，任一步失败整体回滚；空购物车返回 EMPTY_CART，库存不足返回
     * INSUFFICIENT_STOCK，并发扣减失败返回 ORDER_STOCK_CONFLICT。
     *
     * @param authentication 当前登录身份。
     * @param request        来源、幂等键、联系人信息，以及立即购买时的 SKU 与数量。
     * @return 新订单详情，含下单时的商品快照；金额单位为分。
     */
    @PostMapping
    public ApiResponse<OrderDtos.OrderDetailView> create(Authentication authentication,
            @Valid @RequestBody OrderDtos.CreateOrderRequest request) {
        return ApiResponse.success(orderService.create(CurrentUser.requireId(authentication), request));
    }

    /**
     * 分页读取当前用户订单。
     * <p>
     * 只返回本人订单，按创建时间倒序；条目数取自订单明细快照，不受商品后续改动影响。
     *
     * @param authentication 当前登录身份。
     * @param query          分页参数。
     * @return 订单列表分页。
     */
    @GetMapping
    public ApiResponse<PageResult<OrderDtos.OrderListView>> list(Authentication authentication,
            @Valid @ModelAttribute PageQuery query) {
        return ApiResponse.success(orderService.list(CurrentUser.requireId(authentication), query));
    }

    /**
     * 读取当前用户订单详情。
     * <p>
     * 查询按 userId 限定，避免通过自增 ID 探测他人订单；不存在或非本人订单统一返回
     * ORDER_NOT_FOUND。
     *
     * @param authentication 当前登录身份。
     * @param id             订单 ID。
     * @return 订单详情与商品快照。
     */
    @GetMapping("/{id}")
    public ApiResponse<OrderDtos.OrderDetailView> detail(Authentication authentication, @PathVariable Long id) {
        return ApiResponse.success(orderService.detail(CurrentUser.requireId(authentication), id));
    }

    /**
     * 对待支付订单执行沙箱支付。
     * <p>
     * 状态机只允许 PENDING_PAYMENT → PAID，其他状态返回 ORDER_STATE_INVALID。mockResult 为
     * FAILURE 时属于可重试的业务失败，不修改订单状态；该接口不代表真实支付渠道。
     *
     * @param authentication 当前登录身份。
     * @param id             订单 ID。
     * @param request        沙箱结果：SUCCESS 或 FAILURE。
     * @return 支付后的订单详情。
     */
    @PostMapping("/{id}/pay")
    public ApiResponse<OrderDtos.OrderDetailView> pay(Authentication authentication, @PathVariable Long id,
            @Valid @RequestBody OrderDtos.PayRequest request) {
        return ApiResponse.success(orderService.pay(CurrentUser.requireId(authentication), id, request.mockResult()));
    }

    /**
     * 取消待支付订单并回补已扣库存。
     * <p>
     * 只有 PENDING_PAYMENT 可取消；库存回补与状态更新同事务，避免出现订单已取消但库存未恢复。
     * 条件更新保证并发下库存只回补一次，被其他状态迁移抢先时返回 ORDER_STATE_INVALID。
     *
     * @param authentication 当前登录身份。
     * @param id             订单 ID。
     * @return 取消后的订单详情。
     */
    @PostMapping("/{id}/cancel")
    public ApiResponse<OrderDtos.OrderDetailView> cancel(Authentication authentication, @PathVariable Long id) {
        return ApiResponse.success(orderService.cancel(CurrentUser.requireId(authentication), id));
    }

}
