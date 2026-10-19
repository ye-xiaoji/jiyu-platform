package com.jiyu.interaction.web;

import com.jiyu.interaction.domain.FavoriteTargetType;
import com.jiyu.interaction.domain.LikeTargetType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * 点赞与收藏接口请求、响应 DTO。
 */
public final class InteractionDtos {
    private InteractionDtos() {
    }

    public record LikeToggleRequest(@NotNull LikeTargetType targetType, @NotNull @Positive Long targetId) {
    }

    public record FavoriteToggleRequest(@NotNull FavoriteTargetType targetType, @NotNull @Positive Long targetId) {
    }

    public record LikeToggleView(boolean liked, int likeCount) {
    }

    public record FavoriteToggleView(boolean favorited, int favoriteCount) {
    }
}
