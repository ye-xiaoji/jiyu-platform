package com.jiyu.intent.controller;
import com.jiyu.intent.dto.PurchaseIntentDtos;

import com.jiyu.common.web.ApiResponse;
import com.jiyu.intent.service.PurchaseIntentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import com.jiyu.common.security.CurrentUser;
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

    /**
     * 提交购买意愿（咨询或采购意向）。
     * <p>
     * 商品必须处于上架状态，否则返回 PRODUCT_NOT_FOUND；同商品同类型已有待处理意向时，
     * 内容完全一致就复用该记录，内容不一致返回 PURCHASE_INTENT_DUPLICATED，提示先去撤回。
     *
     * @param authentication 当前登录身份。
     * @param request        商品、可选 SKU、意向类型、留言与联系方式。
     * @return 新建或复用的意向。
     */
    @PostMapping
    public ApiResponse<PurchaseIntentDtos.UserView> create(Authentication authentication,
            @Valid @RequestBody PurchaseIntentDtos.CreateRequest request) {
        return ApiResponse.success(purchaseIntentService.create(CurrentUser.requireId(authentication), request));
    }

    /**
     * 撤回本人的购买意愿。
     * <p>
     * 只有 PENDING 可撤回，撤回后置为 CANCELED 并保留留痕；重复撤回返回已撤回记录，
     * 其他状态不允许逆向改变。只能操作本人记录，他人记录按不存在处理。
     *
     * @param authentication 当前登录身份。
     * @param id             意向 ID。
     * @return 撤回后的意向。
     */
    @PostMapping("/{id}/cancel")
    public ApiResponse<PurchaseIntentDtos.UserView> cancel(Authentication authentication, @PathVariable Long id) {
        return ApiResponse.success(purchaseIntentService.cancel(CurrentUser.requireId(authentication), id));
    }

}
