package com.jiyu.interaction.controller;
import com.jiyu.interaction.dto.InteractionDtos;

import com.jiyu.common.web.ApiResponse;
import com.jiyu.interaction.service.InteractionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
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

    @PostMapping("/likes/toggle")
    public ApiResponse<InteractionDtos.LikeToggleView> toggleLike(Authentication authentication,
            @Valid @RequestBody InteractionDtos.LikeToggleRequest request) {
        return ApiResponse.success(
                interactionService.toggleLike(userId(authentication), request.targetType(), request.targetId()));
    }

    @PostMapping("/favorites/toggle")
    public ApiResponse<InteractionDtos.FavoriteToggleView> toggleFavorite(Authentication authentication,
            @Valid @RequestBody InteractionDtos.FavoriteToggleRequest request) {
        return ApiResponse.success(
                interactionService.toggleFavorite(userId(authentication), request.targetType(), request.targetId()));
    }

    private Long userId(Authentication authentication) {
        return Long.valueOf(authentication.getName());
    }
}
