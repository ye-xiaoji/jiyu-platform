package com.jiyu.ai.controller;

import com.jiyu.ai.dto.InternalToolDtos;
import com.jiyu.admin.dto.AdminOverviewDtos;
import com.jiyu.ai.service.InternalToolService;
import com.jiyu.common.web.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 内部只读工具接口，仅供 Python AI 服务调用；身份与签名由 {@link com.jiyu.ai.config.InternalToolAuthFilter} 校验。
 */
@RestController
@RequestMapping("/internal/v1/tools")
@RequiredArgsConstructor
public class InternalToolController {
    private final InternalToolService internalToolService;

    /** 用户只取经过内部签名校验的请求头，角色权限由服务层实时核对。 */
    @GetMapping("/admin/overview")
    public ApiResponse<AdminOverviewDtos.Overview> adminOverview(@RequestHeader("X-User-Id") Long userId) {
        return ApiResponse.success(internalToolService.adminOverview(userId));
    }

    /**
     * 商品候选检索。
     * <p>
     * 只返回上架商品，条数上限 5；库存只输出档位。query 为空时按分类/价格条件返回默认排序候选。
     *
     * @param request 关键词、可选分类与价格区间、可选条数。
     * @return 商品候选与命中总数，金额单位为分。
     */
    @PostMapping("/products/search")
    public ApiResponse<InternalToolDtos.ProductSearchResult> searchProducts(
            @Valid @RequestBody InternalToolDtos.ProductSearchRequest request) {
        return ApiResponse.success(internalToolService.searchProducts(request));
    }

    /**
     * 商品与 SKU 快照。
     * <p>
     * 非上架商品按 PRODUCT_NOT_FOUND 处理；SKU 含停用项并标注状态，另给出最低启用 SKU 价格，
     * 避免模型把最低价说成商品主价格。
     *
     * @param id 商品 ID。
     * @return 商品快照与全部 SKU。
     */
    @GetMapping("/products/{id}")
    public ApiResponse<InternalToolDtos.ProductDetail> product(@PathVariable Long id) {
        return ApiResponse.success(internalToolService.productDetail(id));
    }

    /**
     * 文章候选检索。
     * <p>
     * 只返回可见文章，条数上限 3；仅当正文命中关键词时才附节选，节选口径与进程内引擎一致。
     *
     * @param request 关键词与可选条数。
     * @return 文章候选；无正文命中时 excerpt 为空。
     */
    @PostMapping("/articles/search")
    public ApiResponse<InternalToolDtos.ArticleSearchResult> searchArticles(
            @Valid @RequestBody InternalToolDtos.ArticleSearchRequest request) {
        return ApiResponse.success(internalToolService.searchArticles(request));
    }

    /**
     * 当前用户购物车摘要。
     * <p>
     * 用户只来自签名上下文的 X-User-Id，不接受请求体传入；只返回条目、数量与状态。
     *
     * @param userId 签名上下文中的当前用户 ID。
     * @return 购物车条目与条目数。
     */
    @GetMapping("/cart")
    public ApiResponse<InternalToolDtos.CartSummary> cart(@RequestHeader("X-User-Id") Long userId) {
        return ApiResponse.success(internalToolService.cartSummary(userId));
    }

    /** 最近订单只读取已校验的 X-User-Id，响应不包含联系人、邮箱或备注。 */
    @GetMapping("/orders/recent")
    public ApiResponse<InternalToolDtos.OrderSummaryResult> recentOrders(
            @RequestHeader("X-User-Id") Long userId, @RequestParam(required = false) Integer limit) {
        return ApiResponse.success(internalToolService.recentOrders(userId, limit));
    }
}
