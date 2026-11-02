package com.jiyu.interaction.dto;

import com.jiyu.community.enums.ArticleCategory;
import com.jiyu.interaction.enums.FavoriteTargetType;
import com.jiyu.user.enums.UserRole;
import com.jiyu.user.enums.UserStatus;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/**
 * 个人中心接口请求与响应 DTO。
 */
public final class MeDtos {
    private MeDtos() {
    }

    public record ProfileView(Long id, String username, String nickname, String avatarUrl, String bio,
            ArticleCategory techDirection, String email, UserRole role, UserStatus status, Instant createdAt) {
    }

    public record UpdateProfileRequest(@Size(max = 64) String nickname,
            @Size(max = 512) @Pattern(regexp = "^$|https?://.+|/api/media/\\d+", message = "头像 URL 必须是 http(s) 地址或站内媒体地址") String avatarUrl,
            @Size(max = 200) String bio, @Size(max = 32) String techDirection) {
        @AssertTrue(message = "昵称不能为空")
        public boolean isNicknameValid() {
            return nickname == null || !nickname.isBlank();
        }
    }

    public record ChangePasswordRequest(@NotBlank String oldPassword,
            @NotBlank @Size(min = 8, max = 64) @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$") String newPassword) {
    }

    public record SendEmailCodeRequest(@NotBlank @jakarta.validation.constraints.Email @Size(max = 128) String newEmail,
            @NotBlank String password) {
    }

    public record CommentView(Long id, com.jiyu.community.enums.CommentTargetType targetType, Long targetId,
            String targetTitle, boolean targetExists,
            com.jiyu.community.enums.ContentVisibilityStatus visibilityStatus, String content, Instant createdAt) {
    }

    public record FavoriteItemView(Long favoriteId, FavoriteTargetType targetType, Long targetId, String title,
            String coverUrl, Instant favoritedAt) {
    }

    public record StatsView(long postCount, long articleCount, long favoriteCount, long likeReceived) {
    }
}
