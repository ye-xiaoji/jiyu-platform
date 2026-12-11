package com.jiyu.intent.controller;
import com.jiyu.intent.dto.PurchaseIntentDtos;

import com.jiyu.common.web.ApiResponse;
import com.jiyu.common.web.PageQuery;
import com.jiyu.common.web.PageResult;
import com.jiyu.intent.service.PurchaseIntentService;
import com.jiyu.intent.enums.PurchaseIntentStatus;
import com.jiyu.intent.enums.PurchaseIntentType;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理后台购买意愿接口；管理员只能筛选和推进状态，不删除线索。
 */
@RestController
@RequestMapping("/api/admin/purchase-intents")
@RequiredArgsConstructor
public class AdminPurchaseIntentController {
    private final PurchaseIntentService purchaseIntentService;

    /**
     * 管理端分页查询购买意愿。
     * <p>
     * 可按状态、类型与商品筛选；返回关联用户信息与联系方式供跟进使用，不提供删除动作。
     *
     * @param query     分页参数。
     * @param status    可选状态筛选。
     * @param type      可选意向类型筛选。
     * @param productId 可选商品筛选。
     * @return 意向分页。
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResult<PurchaseIntentDtos.AdminView>> list(@Valid @ModelAttribute PageQuery query,
            @RequestParam(required = false) PurchaseIntentStatus status,
            @RequestParam(required = false) PurchaseIntentType type, @RequestParam(required = false) Long productId) {
        return ApiResponse.success(purchaseIntentService.adminList(query, status, type, productId));
    }

    /**
     * 推进购买意愿状态。
     * <p>
     * 只允许状态机正向推进：PENDING → CONTACTED → CLOSED；重复设置当前状态按幂等处理，
     * 逆向或跨级推进返回 PURCHASE_INTENT_STATE_INVALID。
     *
     * @param id      意向 ID。
     * @param request 目标状态。
     * @return 更新后的意向。
     */
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PurchaseIntentDtos.AdminView> updateStatus(@PathVariable Long id,
            @Valid @RequestBody PurchaseIntentDtos.StatusRequest request) {
        return ApiResponse.success(purchaseIntentService.updateStatus(id, request.status()));
    }
}
