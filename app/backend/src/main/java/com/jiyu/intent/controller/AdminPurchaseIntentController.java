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

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResult<PurchaseIntentDtos.AdminView>> list(@Valid @ModelAttribute PageQuery query,
            @RequestParam(required = false) PurchaseIntentStatus status,
            @RequestParam(required = false) PurchaseIntentType type, @RequestParam(required = false) Long productId) {
        return ApiResponse.success(purchaseIntentService.adminList(query, status, type, productId));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PurchaseIntentDtos.AdminView> updateStatus(@PathVariable Long id,
            @Valid @RequestBody PurchaseIntentDtos.StatusRequest request) {
        return ApiResponse.success(purchaseIntentService.updateStatus(id, request.status()));
    }
}
