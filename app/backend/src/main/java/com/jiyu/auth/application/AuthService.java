package com.jiyu.auth.application;

import com.jiyu.auth.domain.CodePurpose;
import com.jiyu.auth.web.AuthDtos;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.common.security.JwtProperties;
import com.jiyu.common.security.JwtTokenProvider;
import com.jiyu.user.application.UserAccountService;
import com.jiyu.user.domain.UserStatus;
import com.jiyu.user.infrastructure.persistence.UserDO;
import com.jiyu.user.infrastructure.persistence.UserMapper;
import java.security.SecureRandom;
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
    private final SecureRandom random = new SecureRandom();

    public AuthService(UserAccountService users, VerificationCodeService codes, RefreshTokenStore refreshTokens,
            JwtTokenProvider jwt, JwtProperties jwtProperties, PasswordEncoder passwordEncoder, UserMapper userMapper) {
        this.users = users;
        this.codes = codes;
        this.refreshTokens = refreshTokens;
        this.jwt = jwt;
        this.jwtProperties = jwtProperties;
        this.passwordEncoder = passwordEncoder;
        this.userMapper = userMapper;
    }

    @Transactional
    public void register(AuthDtos.RegisterRequest request) {
        UserDO user = users.createPendingUser(users.normalizeEmail(request.email()), request.username(),
                request.password(), request.nickname());
        codes.send(CodePurpose.VERIFY_EMAIL, user.getEmail(), false);
    }

    public void sendCode(String email) {
        UserDO user = users.findForLogin(email);
        if (user != null && user.getStatus() == UserStatus.UNVERIFIED)
            codes.send(CodePurpose.VERIFY_EMAIL, user.getEmail(), true);
    }

    @Transactional
    public void verifyEmail(String email, String code) {
        codes.verify(CodePurpose.VERIFY_EMAIL, email, code);
        if (users.markEmailVerifiedAndActivate(email) == null)
            throw new BizException(ErrorCode.VERIFICATION_CODE_INVALID);
    }

    public AuthDtos.TokenResponse login(String identifier, String password) {
        UserDO user = users.findForLogin(identifier);
        if (user == null || user.getStatus() == UserStatus.DELETED)
            throw new BizException(ErrorCode.CREDENTIALS_INVALID);
        if (user.getStatus() == UserStatus.DISABLED)
            throw new BizException(ErrorCode.ACCOUNT_DISABLED);
        if (user.getStatus() == UserStatus.UNVERIFIED || !Boolean.TRUE.equals(user.getEmailVerified()))
            throw new BizException(ErrorCode.EMAIL_NOT_VERIFIED);
        if (!users.passwordMatches(user, password))
            throw new BizException(ErrorCode.CREDENTIALS_INVALID);
        return issueTokens(user);
    }

    public AuthDtos.TokenResponse refresh(String token) {
        Long userId = refreshTokens.findUserId(token);
        if (userId == null)
            throw new BizException(ErrorCode.REFRESH_TOKEN_INVALID);
        refreshTokens.delete(token);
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
        codes.send(CodePurpose.RESET_PASSWORD, email, true);
    }

    /**
     * 校验重置验证码后修改密码；禁用账号不能借此恢复，未验证账号可被邮箱证明激活。
     */
    @Transactional
    public void resetPassword(AuthDtos.PasswordResetConfirmRequest request) {
        String email = users.normalizeEmail(request.email());
        codes.verify(CodePurpose.RESET_PASSWORD, email, request.code());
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
        UserDO user = requireNormalUser(userId);
        if (!users.passwordMatches(user, password))
            throw new BizException(ErrorCode.CREDENTIALS_INVALID, "当前密码不正确");
        String normalized = users.normalizeEmail(newEmail);
        if (normalized.equals(user.getEmail()))
            throw new BizException(ErrorCode.EMAIL_UNCHANGED);
        codes.send(CodePurpose.CHANGE_EMAIL, normalized, true);
    }

    /**
     * 校验当前密码与新邮箱验证码后完成换绑，并激活未验证账号。
     */
    @Transactional
    public AuthDtos.UserView changeEmail(Long userId, AuthDtos.ChangeEmailRequest request) {
        UserDO user = requireNormalUser(userId);
        if (!users.passwordMatches(user, request.password()))
            throw new BizException(ErrorCode.CREDENTIALS_INVALID, "当前密码不正确");
        String normalized = users.normalizeEmail(request.newEmail());
        if (normalized.equals(user.getEmail()))
            throw new BizException(ErrorCode.EMAIL_UNCHANGED);
        UserDO occupied = users.findByEmail(normalized);
        if (occupied != null && !occupied.getId().equals(userId))
            throw new BizException(ErrorCode.EMAIL_TAKEN);
        codes.verify(CodePurpose.CHANGE_EMAIL, normalized, request.code());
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
