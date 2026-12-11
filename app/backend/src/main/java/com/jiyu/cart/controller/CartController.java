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
     * <p>
     * 失效条目不静默删除，而是用 CartItemState 标记（下架、库存不足等）交给前端提示；
     * 金额单位为分。
     *
     * @param authentication 当前登录身份。
     * @return 购物车条目与合计金额。
     */
    @GetMapping
    public ApiResponse<CartDtos.CartView> list(Authentication authentication) {
        return ApiResponse.success(cartService.list(CurrentUser.requireId(authentication)));
    }

    /**
     * 添加 SKU 到当前用户购物车。
     * <p>
     * 同一用户与 SKU 合并数量，单条上限为 min(库存, 99)；SKU 或商品不可购买返回对应业务码，
     * 超出上限返回 INSUFFICIENT_STOCK。只做加购，不结算也不扣减库存。
     *
     * @param authentication 当前登录身份。
     * @param request        SKU ID 与数量（1–99）。
     * @return 加购后的购物车条目数。
     */
    @PostMapping("/items")
    public ApiResponse<CartDtos.AddItemView> add(Authentication authentication,
            @Valid @RequestBody CartDtos.AddItemRequest request) {
        return ApiResponse.success(cartService.add(CurrentUser.requireId(authentication), request.skuId(), request.quantity()));
    }

    /**
     * 直接修改当前用户购物车条目数量。
     * <p>
     * 参数是目标数量而非增量，上限为 min(库存, 99)；条目不属于当前用户返回 CART_ITEM_NOT_FOUND，
     * 并发改写失败返回 VERSION_CONFLICT。
     *
     * @param authentication 当前登录身份。
     * @param id             购物车条目 ID。
     * @param request        目标数量（1–99）。
     * @return 统一响应信封，成功时 data 为 null。
     */
    @PatchMapping("/items/{id}")
    public ApiResponse<Void> update(Authentication authentication, @PathVariable Long id,
            @Valid @RequestBody CartDtos.UpdateItemRequest request) {
        cartService.update(CurrentUser.requireId(authentication), id, request.quantity());
        return ApiResponse.success(null);
    }

    /**
     * 删除当前用户购物车条目。
     * <p>
     * 按当前用户过滤后删除；条目不存在时保持幂等成功，删除他人条目返回 CART_ITEM_NOT_FOUND。
     *
     * @param authentication 当前登录身份。
     * @param id             购物车条目 ID。
     * @return 统一响应信封，成功时 data 为 null。
     */
    @DeleteMapping("/items/{id}")
    public ApiResponse<Void> remove(Authentication authentication, @PathVariable Long id) {
        cartService.remove(CurrentUser.requireId(authentication), id);
        return ApiResponse.success(null);
    }

    /**
     * 清空当前用户购物车。
     * <p>
     * 只删除当前用户的条目，不影响其他用户；购物车已为空时同样成功。
     *
     * @param authentication 当前登录身份。
     * @return 统一响应信封，成功时 data 为 null。
     */
    @DeleteMapping
    public ApiResponse<Void> clear(Authentication authentication) {
        cartService.clear(CurrentUser.requireId(authentication));
        return ApiResponse.success(null);
    }

}
