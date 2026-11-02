package com.jiyu.admin.projection;

import com.jiyu.user.enums.UserRole;
import com.jiyu.user.enums.UserStatus;
import java.time.Instant;

/**
 * 管理端用户列表投影；不携带 password_hash。
 */
public record AdminUserPageRow(Long id, String username, String nickname, String email, UserRole role,
        UserStatus status, Boolean emailVerified, Instant createdAt) {
}
