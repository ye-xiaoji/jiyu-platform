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

    /**
     * 注册账号并发送邮箱验证码。
     * <p>
     * 创建状态为 UNVERIFIED 的用户后立即发码；用户名或邮箱重复分别返回 USERNAME_TAKEN / EMAIL_TAKEN。
     * 账号需完成邮箱验证才能登录，本接口不直接签发令牌。
     *
     * @param request     注册请求：邮箱、用户名、密码与可选昵称。
     * @param httpRequest 用于取客户端 IP，写入注册审计日志。
     * @return 统一响应信封，成功时 data 为 null。
     */
    @PostMapping("/register")
    public ApiResponse<Void> register(@Valid @RequestBody AuthDtos.RegisterRequest request, HttpServletRequest httpRequest) {
        authService.register(request, clientIp(httpRequest));
        return ApiResponse.success(null);
    }

    /**
     * 向未验证账号重发邮箱验证码。
     * <p>
     * 邮箱未注册或账号已不是 UNVERIFIED 时同样返回成功，避免通过响应差异枚举账号；
     * 实际发送受冷却、每日次数与失败惩罚限制。
     *
     * @param request     仅含 email 的发码请求。
     * @param httpRequest 用于取客户端 IP 做限流与审计。
     * @return 统一响应信封，成功时 data 为 null。
     */
    @PostMapping("/send-verification-code")
    public ApiResponse<Void> sendCode(@Valid @RequestBody AuthDtos.EmailRequest request, HttpServletRequest httpRequest) {
        authService.sendCode(request.email(), clientIp(httpRequest));
        return ApiResponse.success(null);
    }

    /**
     * 校验邮箱验证码并激活账号。
     * <p>
     * 按 VERIFY_EMAIL 用途校验一次性验证码，通过后把账号从 UNVERIFIED 置为 NORMAL 并标记邮箱已验证；
     * 验证码错误、过期或超出尝试次数返回 VERIFICATION_CODE_INVALID。
     *
     * @param request     邮箱与 6 位验证码。
     * @param httpRequest 用于取客户端 IP 做限流与审计。
     * @return 统一响应信封，成功时 data 为 null。
     */
    @PostMapping("/verify-email")
    public ApiResponse<Void> verify(@Valid @RequestBody AuthDtos.VerifyEmailRequest request,
            HttpServletRequest httpRequest) {
        authService.verifyEmail(request.email(), request.code(), clientIp(httpRequest));
        return ApiResponse.success(null);
    }

    /**
     * 发送重置密码验证码。
     * <p>
     * 无论邮箱是否注册都走同一用途、冷却与发送路径，响应不随注册状态变化，避免枚举账号。
     *
     * @param request     仅含 email 的请求。
     * @param httpRequest 用于取客户端 IP 做限流与审计。
     * @return 统一响应信封，成功时 data 为 null。
     */
    @PostMapping("/password-reset/send-code")
    public ApiResponse<Void> sendPasswordResetCode(@Valid @RequestBody AuthDtos.PasswordResetSendCodeRequest request,
            HttpServletRequest httpRequest) {
        authService.sendPasswordResetCode(request.email(), clientIp(httpRequest));
        return ApiResponse.success(null);
    }

    /**
     * 校验重置验证码并重置密码。
     * <p>
     * 校验 RESET_PASSWORD 用途的验证码后写入新密码哈希，并吊销该用户全部 Refresh Token；
     * 已删除账号按验证码无效处理，已禁用账号返回 ACCOUNT_DISABLED。
     *
     * @param request     邮箱、6 位验证码与新密码。
     * @param httpRequest 用于取客户端 IP 做限流与审计。
     * @return 统一响应信封，成功时 data 为 null。
     */
    @PostMapping("/password-reset/confirm")
    public ApiResponse<Void> resetPassword(@Valid @RequestBody AuthDtos.PasswordResetConfirmRequest request,
            HttpServletRequest httpRequest) {
        authService.resetPassword(request, clientIp(httpRequest));
        return ApiResponse.success(null);
    }

    /**
     * 账号密码登录并签发令牌对。
     * <p>
     * identifier 支持用户名或邮箱；账号不存在、密码错误与已删除统一返回 CREDENTIALS_INVALID，
     * 失败次数同时按账号和来源 IP 计数，超限后即使密码正确也会拒绝（防爆破）。
     * DISABLED 返回 ACCOUNT_DISABLED，未验证邮箱返回 EMAIL_NOT_VERIFIED；成功后清零失败计数。
     *
     * @param request     登录请求：identifier 为用户名或邮箱，password 为明文密码。
     * @param httpRequest 用于取客户端 IP 做失败计数与审计。
     * @return 令牌对与当前用户信息。
     */
    @PostMapping("/login")
    public ApiResponse<AuthDtos.TokenResponse> login(@Valid @RequestBody AuthDtos.LoginRequest request,
            HttpServletRequest httpRequest) {
        return ApiResponse.success(authService.login(request.identifier(), request.password(), clientIp(httpRequest)));
    }

    /**
     * 用 Refresh Token 换取新的令牌对。
     * <p>
     * Refresh Token 一次性使用：校验并消费旧令牌后签发新令牌对，旧令牌立即失效；
     * 令牌不存在、已被使用或账号不再是 NORMAL 状态统一返回 REFRESH_TOKEN_INVALID。
     *
     * @param request 携带 refreshToken 的刷新请求。
     * @return 新的令牌对与当前用户信息。
     */
    @PostMapping("/refresh")
    public ApiResponse<AuthDtos.TokenResponse> refresh(@Valid @RequestBody AuthDtos.RefreshRequest request) {
        return ApiResponse.success(authService.refresh(request.refreshToken()));
    }

    /**
     * 退出登录并吊销 Refresh Token。
     * <p>
     * 从刷新令牌白名单删除该令牌，重复调用同样返回成功；Access Token 不做黑名单，
     * 会在自身剩余有效期内继续可用。
     *
     * @param request 携带 refreshToken 的请求。
     * @return 统一响应信封，成功时 data 为 null。
     */
    @PostMapping("/logout")
    public ApiResponse<Void> logout(@Valid @RequestBody AuthDtos.RefreshRequest request) {
        authService.logout(request.refreshToken());
        return ApiResponse.success(null);
    }

    /**
     * 查询当前登录用户信息。
     * <p>
     * 用户不存在或已删除返回 AUTH_REQUIRED，已禁用返回 ACCOUNT_DISABLED。
     *
     * @param authentication Spring Security 身份，getName() 即用户 ID。
     * @return 当前用户视图，含角色、状态与是否需要强制改密。
     */
    @GetMapping("/me")
    public ApiResponse<AuthDtos.UserView> me(Authentication authentication) {
        return ApiResponse.success(authService.me(Long.valueOf(authentication.getName())));
    }

    private String clientIp(HttpServletRequest request) {
        return request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
    }
}
