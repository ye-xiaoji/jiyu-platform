package com.jiyu.auth.service;

import com.jiyu.auth.store.RefreshTokenStore;
import com.jiyu.auth.store.AuthRateLimitStore;

import com.jiyu.auth.config.AuthSecurityProperties;
import com.jiyu.auth.enums.CodePurpose;
import com.jiyu.auth.dto.AuthDtos;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.common.security.JwtProperties;
import com.jiyu.common.security.JwtTokenProvider;
import com.jiyu.auth.store.AuthRedisKeys;
import com.jiyu.user.service.UserAccountService;
import com.jiyu.user.enums.UserStatus;
import com.jiyu.user.entity.UserDO;
import com.jiyu.user.mapper.UserMapper;
import java.security.SecureRandom;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 登录鉴权用例编排。
 */
@Service
public class AuthService {
    private final UserAccountService users;
    private final VerificationCodeService codes;
    private final RefreshTokenStore refreshTokens;
    private final JwtTokenProvider jwt;
    private final JwtProperties jwtProperties;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final AuthSecurityProperties securityProperties;
    private final AuthRateLimitStore rateLimits;
    private final AuthAuditService audit;
    private final SecureRandom random = new SecureRandom();
    private final String dummyPasswordHash = "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";

    public AuthService(UserAccountService users, VerificationCodeService codes, RefreshTokenStore refreshTokens,
            JwtTokenProvider jwt, JwtProperties jwtProperties, PasswordEncoder passwordEncoder, UserMapper userMapper,
            AuthSecurityProperties securityProperties, AuthRateLimitStore rateLimits, AuthAuditService audit) {
        this.users = users;
        this.codes = codes;
        this.refreshTokens = refreshTokens;
        this.jwt = jwt;
        this.jwtProperties = jwtProperties;
        this.passwordEncoder = passwordEncoder;
        this.userMapper = userMapper;
        this.securityProperties = securityProperties;
        this.rateLimits = rateLimits;
        this.audit = audit;
    }

    @Transactional
    public void register(AuthDtos.RegisterRequest request) {
        register(request, "unknown");
    }

    @Transactional
    public void register(AuthDtos.RegisterRequest request, String ip) {
        UserDO user = users.createPendingUser(users.normalizeEmail(request.email()), request.username(),
                request.password(), request.nickname());
        codes.send(CodePurpose.VERIFY_EMAIL, user.getEmail(), false, ip);
        audit.record("register", user.getEmail(), ip, "SUCCESS", "account_created");
    }

    public void sendCode(String email) {
        sendCode(email, "unknown");
    }

    public void sendCode(String email, String ip) {
        UserDO user = users.findForLogin(email);
        if (user != null && user.getStatus() == UserStatus.UNVERIFIED)
            codes.send(CodePurpose.VERIFY_EMAIL, user.getEmail(), true, ip);
    }

    @Transactional
    public void verifyEmail(String email, String code) {
        verifyEmail(email, code, "unknown");
    }

    @Transactional
    public void verifyEmail(String email, String code, String ip) {
        codes.verify(CodePurpose.VERIFY_EMAIL, email, code, ip);
        if (users.markEmailVerifiedAndActivate(email) == null)
            throw new BizException(ErrorCode.VERIFICATION_CODE_INVALID);
    }

    public AuthDtos.TokenResponse login(String identifier, String password) {
        return login(identifier, password, "unknown");
    }

    public AuthDtos.TokenResponse login(String identifier, String password, String ip) {
        UserDO user = users.findForLogin(identifier);
        String normalizedIdentifier = identifier == null ? "unknown" : identifier.trim().toLowerCase(Locale.ROOT);
        String accountKey = user == null ? AuthRedisKeys.loginAccount(normalizedIdentifier)
                : AuthRedisKeys.loginUser(user.getId());
        boolean accountBlocked = rateLimits.isBlocked(accountKey,
                securityProperties.loginMaxFailures());
        boolean ipBlocked = rateLimits.isBlocked(AuthRedisKeys.loginIp(ip), securityProperties.loginIpMaxFailures());
        if (accountBlocked || ipBlocked) {
            audit.record("login", normalizedIdentifier, ip, "BLOCKED", "rate_limit");
            throw new BizException(ErrorCode.CREDENTIALS_INVALID);
        }
        boolean passwordMatches = user == null ? passwordEncoder.matches(password, dummyPasswordHash)
                : users.passwordMatches(user, password);
        if (!passwordMatches) {
            boolean accountAllowed = rateLimits.tryAcquire(accountKey,
                    securityProperties.loginMaxFailures(), securityProperties.loginFailureWindow());
            boolean ipAllowed = rateLimits.tryAcquire(AuthRedisKeys.loginIp(ip), securityProperties.loginIpMaxFailures(),
                    securityProperties.loginIpWindow());
            audit.record("login", normalizedIdentifier, ip, "BLOCKED", accountAllowed && ipAllowed
                    ? "invalid_credentials" : "rate_limit");
            throw new BizException(ErrorCode.CREDENTIALS_INVALID);
        }
        if (user == null || user.getStatus() == UserStatus.DELETED) {
            audit.record("login", normalizedIdentifier, ip, "BLOCKED", "invalid_credentials");
            throw new BizException(ErrorCode.CREDENTIALS_INVALID);
        }
        if (user.getStatus() == UserStatus.DISABLED) {
            audit.record("login", normalizedIdentifier, ip, "BLOCKED", "account_disabled");
            throw new BizException(ErrorCode.ACCOUNT_DISABLED);
        }
        if (user.getStatus() == UserStatus.UNVERIFIED || !Boolean.TRUE.equals(user.getEmailVerified())) {
            audit.record("login", normalizedIdentifier, ip, "BLOCKED", "email_not_verified");
            throw new BizException(ErrorCode.EMAIL_NOT_VERIFIED);
        }
        rateLimits.reset(accountKey);
        rateLimits.reset(AuthRedisKeys.loginIp(ip));
        audit.record("login", normalizedIdentifier, ip, "SUCCESS", "password");
        return issueTokens(user);
    }

    public AuthDtos.TokenResponse refresh(String token) {
        Long userId = refreshTokens.consume(token);
        if (userId == null)
            throw new BizException(ErrorCode.REFRESH_TOKEN_INVALID);
        UserDO user = users.findById(userId);
        if (user == null || user.getStatus() != UserStatus.NORMAL)
            throw new BizException(ErrorCode.REFRESH_TOKEN_INVALID);
        return issueTokens(user);
    }

    public void logout(String token) {
        refreshTokens.delete(token);
    }

    /**
     * 忘记密码发码始终走同一用途、冷却和发送路径，不根据邮箱是否注册改变响应。
     */
    public void sendPasswordResetCode(String email) {
        sendPasswordResetCode(email, "unknown");
    }

    public void sendPasswordResetCode(String email, String ip) {
        codes.send(CodePurpose.RESET_PASSWORD, email, true, ip);
    }

    /**
     * 校验重置验证码后修改密码；禁用账号不能借此恢复，未验证账号可被邮箱证明激活。
     */
    @Transactional
    public void resetPassword(AuthDtos.PasswordResetConfirmRequest request) {
        resetPassword(request, "unknown");
    }

    @Transactional
    public void resetPassword(AuthDtos.PasswordResetConfirmRequest request, String ip) {
        String email = users.normalizeEmail(request.email());
        codes.verify(CodePurpose.RESET_PASSWORD, email, request.code(), ip);
        UserDO user = users.findForLogin(email);
        if (user == null || user.getStatus() == UserStatus.DELETED) {
            throw new BizException(ErrorCode.VERIFICATION_CODE_INVALID);
        }
        if (user.getStatus() == UserStatus.DISABLED) {
            throw new BizException(ErrorCode.ACCOUNT_DISABLED);
        }
        userMapper.resetPassword(user.getId(), passwordEncoder.encode(request.newPassword()));
        refreshTokens.deleteAllForUser(user.getId());
    }

    /**
     * 校验当前密码并向新邮箱发送改邮箱验证码，避免被盗会话成为开放发信机。
     */
    public void sendChangeEmailCode(Long userId, String newEmail, String password) {
        sendChangeEmailCode(userId, newEmail, password, "unknown");
    }

    public void sendChangeEmailCode(Long userId, String newEmail, String password, String ip) {
        UserDO user = requireNormalUser(userId);
        if (!users.passwordMatches(user, password))
            throw new BizException(ErrorCode.CREDENTIALS_INVALID, "当前密码不正确");
        String normalized = users.normalizeEmail(newEmail);
        if (normalized.equals(user.getEmail()))
            throw new BizException(ErrorCode.EMAIL_UNCHANGED);
        codes.send(CodePurpose.CHANGE_EMAIL, normalized, true, ip);
    }

    /**
     * 校验当前密码与新邮箱验证码后完成换绑，并激活未验证账号。
     */
    @Transactional
    public AuthDtos.UserView changeEmail(Long userId, AuthDtos.ChangeEmailRequest request) {
        return changeEmail(userId, request, "unknown");
    }

    @Transactional
    public AuthDtos.UserView changeEmail(Long userId, AuthDtos.ChangeEmailRequest request, String ip) {
        UserDO user = requireNormalUser(userId);
        if (!users.passwordMatches(user, request.password()))
            throw new BizException(ErrorCode.CREDENTIALS_INVALID, "当前密码不正确");
        String normalized = users.normalizeEmail(request.newEmail());
        if (normalized.equals(user.getEmail()))
            throw new BizException(ErrorCode.EMAIL_UNCHANGED);
        UserDO occupied = users.findByEmail(normalized);
        if (occupied != null && !occupied.getId().equals(userId))
            throw new BizException(ErrorCode.EMAIL_TAKEN);
        codes.verify(CodePurpose.CHANGE_EMAIL, normalized, request.code(), ip);
        try {
            userMapper.updateEmail(userId, normalized);
        } catch (org.springframework.dao.DuplicateKeyException exception) {
            throw new BizException(ErrorCode.EMAIL_TAKEN);
        }
        refreshTokens.deleteAllForUser(userId);
        return view(requireNormalUser(userId));
    }

    public AuthDtos.UserView me(Long userId) {
        UserDO user = users.findById(userId);
        if (user == null || user.getStatus() == UserStatus.DELETED)
            throw new BizException(ErrorCode.AUTH_REQUIRED);
        if (user.getStatus() == UserStatus.DISABLED)
            throw new BizException(ErrorCode.ACCOUNT_DISABLED);
        return view(user);
    }

    private AuthDtos.TokenResponse issueTokens(UserDO user) {
        String access = jwt.createAccessToken(user.getId(), user.getRole().name(),
                Boolean.TRUE.equals(user.getMustChangePassword()));
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String refresh = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        refreshTokens.save(refresh, user.getId(), jwtProperties.refreshTtl());
        return new AuthDtos.TokenResponse(access, refresh, "Bearer", jwtProperties.accessTtl().toSeconds(), view(user));
    }

    private AuthDtos.UserView view(UserDO user) {
        return new AuthDtos.UserView(user.getId(), user.getUsername(), user.getNickname(), user.getEmail(),
                user.getRole(), user.getStatus(), user.getEmailVerified(), user.getMustChangePassword(),
                user.getCreatedAt());
    }

    private UserDO requireNormalUser(Long userId) {
        UserDO user = users.findById(userId);
        if (user == null || user.getStatus() == UserStatus.DELETED)
            throw new BizException(ErrorCode.AUTH_REQUIRED);
        if (user.getStatus() == UserStatus.DISABLED)
            throw new BizException(ErrorCode.ACCOUNT_DISABLED);
        return user;
    }
}
