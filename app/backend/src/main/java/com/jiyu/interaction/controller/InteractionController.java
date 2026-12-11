package com.jiyu.interaction.controller;
import com.jiyu.interaction.dto.InteractionDtos;

import com.jiyu.common.web.ApiResponse;
import com.jiyu.interaction.service.InteractionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import com.jiyu.common.security.CurrentUser;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 登录用户的点赞与收藏切换接口；未加入 GET 放行清单。
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class InteractionController {
    private final InteractionService interactionService;

    /**
     * 点赞或取消点赞（同一接口切换）。
     * <p>
     * 按当前用户与目标加事务锁后判断：未点赞则新增关系并加计数，已点赞则删除关系并减计数，
     * 重复请求不会重复累加。目标不存在或不可见返回 CONTENT_NOT_FOUND；评论点赞不在支持范围内。
     *
     * @param authentication 当前登录身份。
     * @param request        目标类型（POST / ARTICLE）与目标 ID。
     * @return 切换后的点赞状态与最新点赞数。
     */
    @PostMapping("/likes/toggle")
    public ApiResponse<InteractionDtos.LikeToggleView> toggleLike(Authentication authentication,
            @Valid @RequestBody InteractionDtos.LikeToggleRequest request) {
        return ApiResponse.success(
                interactionService.toggleLike(CurrentUser.requireId(authentication), request.targetType(), request.targetId()));
    }

    /**
     * 收藏或取消收藏（同一接口切换）。
     * <p>
     * 商品、动态与文章共用收藏关系表但各自维护计数，同样按用户与目标加锁，重复请求不会重复累加。
     * 目标不存在或不可见返回 CONTENT_NOT_FOUND。
     *
     * @param authentication 当前登录身份。
     * @param request        目标类型（POST / ARTICLE / PRODUCT）与目标 ID。
     * @return 切换后的收藏状态与最新收藏数。
     */
    @PostMapping("/favorites/toggle")
    public ApiResponse<InteractionDtos.FavoriteToggleView> toggleFavorite(Authentication authentication,
            @Valid @RequestBody InteractionDtos.FavoriteToggleRequest request) {
        return ApiResponse.success(
                interactionService.toggleFavorite(CurrentUser.requireId(authentication), request.targetType(), request.targetId()));
    }

}
