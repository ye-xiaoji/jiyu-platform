package com.jiyu.auth.web;

import com.jiyu.user.domain.UserRole;
import com.jiyu.user.domain.UserStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/**
 * 登录鉴权请求和响应 DTO。
 */
public final class AuthDtos {
    private AuthDtos() {
    }

    public record RegisterRequest(@NotBlank @Email @Size(max = 128) String email,
            @NotBlank @Pattern(regexp = "^[A-Za-z][A-Za-z0-9_]{2,19}$") String username,
            @NotBlank @Size(min = 8, max = 64) @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$") String password,
            @Size(max = 64) String nickname) {
    }

    public record EmailRequest(@NotBlank @Email @Size(max = 128) String email) {
    }

    public record VerifyEmailRequest(@NotBlank @Email String email, @NotBlank @Pattern(regexp = "\\d{6}") String code) {
    }

    public record LoginRequest(@NotBlank String identifier, @NotBlank String password) {
    }

    public record RefreshRequest(@NotBlank String refreshToken) {
    }

    public record PasswordResetSendCodeRequest(@NotBlank @Email @Size(max = 128) String email) {
    }

    public record PasswordResetConfirmRequest(@NotBlank @Email @Size(max = 128) String email,
            @NotBlank @Pattern(regexp = "\\d{6}") String code,
            @NotBlank @Size(min = 8, max = 64) @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$") String newPassword) {
    }

    public record ChangeEmailRequest(@NotBlank @Email @Size(max = 128) String newEmail, @NotBlank String password,
            @NotBlank @Pattern(regexp = "\\d{6}") String code) {
    }

    public record TokenResponse(String accessToken, String refreshToken, String tokenType, long expiresIn,
            UserView user) {
    }

    public record UserView(Long id, String username, String nickname, String email, UserRole role, UserStatus status,
            Boolean emailVerified, Boolean mustChangePassword, Instant createdAt) {
    }
}
