package com.jiyu.cart.controller;
import com.jiyu.cart.dto.CartDtos;

import com.jiyu.cart.service.CartService;
import com.jiyu.common.web.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import com.jiyu.common.security.CurrentUser;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 当前登录用户的购物车接口，不提供结算和库存扣减。
 */
@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {
    private final CartService cartService;

    /**
     * 获取当前用户购物车及实时商品状态。
     */
    @GetMapping
    public ApiResponse<CartDtos.CartView> list(Authentication authentication) {
        return ApiResponse.success(cartService.list(CurrentUser.requireId(authentication)));
    }

    /**
     * 添加 SKU 到当前用户购物车。
     */
    @PostMapping("/items")
    public ApiResponse<CartDtos.AddItemView> add(Authentication authentication,
            @Valid @RequestBody CartDtos.AddItemRequest request) {
        return ApiResponse.success(cartService.add(CurrentUser.requireId(authentication), request.skuId(), request.quantity()));
    }

    /**
     * 直接修改当前用户购物车条目数量。
     */
    @PatchMapping("/items/{id}")
    public ApiResponse<Void> update(Authentication authentication, @PathVariable Long id,
            @Valid @RequestBody CartDtos.UpdateItemRequest request) {
        cartService.update(CurrentUser.requireId(authentication), id, request.quantity());
        return ApiResponse.success(null);
    }

    /**
     * 删除当前用户购物车条目。
     */
    @DeleteMapping("/items/{id}")
    public ApiResponse<Void> remove(Authentication authentication, @PathVariable Long id) {
        cartService.remove(CurrentUser.requireId(authentication), id);
        return ApiResponse.success(null);
    }

    /**
     * 清空当前用户购物车。
     */
    @DeleteMapping
    public ApiResponse<Void> clear(Authentication authentication) {
        cartService.clear(CurrentUser.requireId(authentication));
        return ApiResponse.success(null);
    }

}
