package com.jiyu.auth.controller;

import com.jiyu.auth.dto.AuthDtos;

import com.jiyu.auth.service.AuthService;
import com.jiyu.common.web.ApiResponse;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 登录鉴权接口。
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ApiResponse<Void> register(@Valid @RequestBody AuthDtos.RegisterRequest request, HttpServletRequest httpRequest) {
        authService.register(request, clientIp(httpRequest));
        return ApiResponse.success(null);
    }

    @PostMapping("/send-verification-code")
    public ApiResponse<Void> sendCode(@Valid @RequestBody AuthDtos.EmailRequest request, HttpServletRequest httpRequest) {
        authService.sendCode(request.email(), clientIp(httpRequest));
        return ApiResponse.success(null);
    }

    @PostMapping("/verify-email")
    public ApiResponse<Void> verify(@Valid @RequestBody AuthDtos.VerifyEmailRequest request,
            HttpServletRequest httpRequest) {
        authService.verifyEmail(request.email(), request.code(), clientIp(httpRequest));
        return ApiResponse.success(null);
    }

    @PostMapping("/password-reset/send-code")
    public ApiResponse<Void> sendPasswordResetCode(@Valid @RequestBody AuthDtos.PasswordResetSendCodeRequest request,
            HttpServletRequest httpRequest) {
        authService.sendPasswordResetCode(request.email(), clientIp(httpRequest));
        return ApiResponse.success(null);
    }

    @PostMapping("/password-reset/confirm")
    public ApiResponse<Void> resetPassword(@Valid @RequestBody AuthDtos.PasswordResetConfirmRequest request,
            HttpServletRequest httpRequest) {
        authService.resetPassword(request, clientIp(httpRequest));
        return ApiResponse.success(null);
    }

    @PostMapping("/login")
    public ApiResponse<AuthDtos.TokenResponse> login(@Valid @RequestBody AuthDtos.LoginRequest request,
            HttpServletRequest httpRequest) {
        return ApiResponse.success(authService.login(request.identifier(), request.password(), clientIp(httpRequest)));
    }

    @PostMapping("/refresh")
    public ApiResponse<AuthDtos.TokenResponse> refresh(@Valid @RequestBody AuthDtos.RefreshRequest request) {
        return ApiResponse.success(authService.refresh(request.refreshToken()));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@Valid @RequestBody AuthDtos.RefreshRequest request) {
        authService.logout(request.refreshToken());
        return ApiResponse.success(null);
    }

    @GetMapping("/me")
    public ApiResponse<AuthDtos.UserView> me(Authentication authentication) {
        return ApiResponse.success(authService.me(Long.valueOf(authentication.getName())));
    }

    private String clientIp(HttpServletRequest request) {
        return request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
    }
}
