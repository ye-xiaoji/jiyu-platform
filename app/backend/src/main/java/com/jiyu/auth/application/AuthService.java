package com.jiyu.auth.application;

import com.jiyu.auth.web.AuthDtos;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.common.security.JwtProperties;
import com.jiyu.common.security.JwtTokenProvider;
import com.jiyu.user.application.UserAccountService;
import com.jiyu.user.domain.UserStatus;
import com.jiyu.user.infrastructure.persistence.UserDO;
import java.security.SecureRandom;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 登录鉴权用例编排。 */
@Service
public class AuthService {
  private final UserAccountService users;
  private final VerificationCodeService codes;
  private final RefreshTokenStore refreshTokens;
  private final JwtTokenProvider jwt;
  private final JwtProperties jwtProperties;
  private final SecureRandom random = new SecureRandom();

  public AuthService(
      UserAccountService users,
      VerificationCodeService codes,
      RefreshTokenStore refreshTokens,
      JwtTokenProvider jwt,
      JwtProperties jwtProperties) {
    this.users = users;
    this.codes = codes;
    this.refreshTokens = refreshTokens;
    this.jwt = jwt;
    this.jwtProperties = jwtProperties;
  }

  @Transactional
  public void register(AuthDtos.RegisterRequest request) {
    UserDO user =
        users.createPendingUser(
            users.normalizeEmail(request.email()),
            request.username(),
            request.password(),
            request.nickname());
    codes.send(user.getEmail(), false);
  }

  public void sendCode(String email) {
    UserDO user = users.findForLogin(email);
    if (user != null && user.getStatus() == UserStatus.UNVERIFIED)
      codes.send(user.getEmail(), true);
  }

  @Transactional
  public void verifyEmail(String email, String code) {
    codes.verify(email, code);
    if (users.markEmailVerifiedAndActivate(email) == null)
      throw new BizException(ErrorCode.VERIFICATION_CODE_INVALID);
  }

  public AuthDtos.TokenResponse login(String identifier, String password) {
    UserDO user = users.findForLogin(identifier);
    if (user == null || user.getStatus() == UserStatus.DELETED)
      throw new BizException(ErrorCode.CREDENTIALS_INVALID);
    if (user.getStatus() == UserStatus.DISABLED) throw new BizException(ErrorCode.ACCOUNT_DISABLED);
    if (user.getStatus() == UserStatus.UNVERIFIED || !Boolean.TRUE.equals(user.getEmailVerified()))
      throw new BizException(ErrorCode.EMAIL_NOT_VERIFIED);
    if (!users.passwordMatches(user, password))
      throw new BizException(ErrorCode.CREDENTIALS_INVALID);
    return issueTokens(user);
  }

  public AuthDtos.TokenResponse refresh(String token) {
    Long userId = refreshTokens.findUserId(token);
    if (userId == null) throw new BizException(ErrorCode.REFRESH_TOKEN_INVALID);
    refreshTokens.delete(token);
    UserDO user = users.findById(userId);
    if (user == null || user.getStatus() != UserStatus.NORMAL)
      throw new BizException(ErrorCode.REFRESH_TOKEN_INVALID);
    return issueTokens(user);
  }

  public void logout(String token) {
    refreshTokens.delete(token);
  }

  public AuthDtos.UserView me(Long userId) {
    UserDO user = users.findById(userId);
    if (user == null || user.getStatus() == UserStatus.DELETED)
      throw new BizException(ErrorCode.AUTH_REQUIRED);
    if (user.getStatus() == UserStatus.DISABLED) throw new BizException(ErrorCode.ACCOUNT_DISABLED);
    return view(user);
  }

  private AuthDtos.TokenResponse issueTokens(UserDO user) {
    String access = jwt.createAccessToken(user.getId(), user.getRole().name());
    byte[] bytes = new byte[32];
    random.nextBytes(bytes);
    String refresh = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    refreshTokens.save(refresh, user.getId(), jwtProperties.refreshTtl());
    return new AuthDtos.TokenResponse(
        access, refresh, "Bearer", jwtProperties.accessTtl().toSeconds(), view(user));
  }

  private AuthDtos.UserView view(UserDO user) {
    return new AuthDtos.UserView(
        user.getId(),
        user.getUsername(),
        user.getNickname(),
        user.getEmail(),
        user.getRole(),
        user.getStatus(),
        user.getEmailVerified(),
        user.getCreatedAt());
  }
}
