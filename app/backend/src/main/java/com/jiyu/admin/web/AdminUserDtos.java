package com.jiyu.admin.web;

import com.jiyu.user.domain.UserRole;
import com.jiyu.user.domain.UserStatus;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** 管理端用户接口请求和响应 DTO。 */
public final class AdminUserDtos {
  private AdminUserDtos() {}

  public record View(
      Long id,
      String username,
      String nickname,
      String email,
      UserRole role,
      UserStatus status,
      Boolean emailVerified,
      Instant createdAt) {}

  public record StatusRequest(@NotNull UserStatus status) {}
}
