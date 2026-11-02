package com.jiyu.intent.controller;
import com.jiyu.intent.dto.PurchaseIntentDtos;

import com.jiyu.common.web.ApiResponse;
import com.jiyu.intent.service.PurchaseIntentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户购买意愿入口；未登录由默认鉴权拦截，已登录后只操作本人记录。
 */
@RestController
@RequestMapping("/api/purchase-intents")
@RequiredArgsConstructor
public class PurchaseIntentController {
    private final PurchaseIntentService purchaseIntentService;

    @PostMapping
    public ApiResponse<PurchaseIntentDtos.UserView> create(Authentication authentication,
            @Valid @RequestBody PurchaseIntentDtos.CreateRequest request) {
        return ApiResponse.success(purchaseIntentService.create(userId(authentication), request));
    }

    @PostMapping("/{id}/cancel")
    public ApiResponse<PurchaseIntentDtos.UserView> cancel(Authentication authentication, @PathVariable Long id) {
        return ApiResponse.success(purchaseIntentService.cancel(userId(authentication), id));
    }

    private Long userId(Authentication authentication) {
        return Long.valueOf(authentication.getName());
    }
}
