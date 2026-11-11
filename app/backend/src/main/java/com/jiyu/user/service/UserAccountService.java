package com.jiyu.user.service;

import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.user.enums.UserRole;
import com.jiyu.user.enums.UserStatus;
import com.jiyu.user.entity.UserDO;
import com.jiyu.user.mapper.UserMapper;
import java.util.Locale;
import java.util.Collection;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 用户账号状态和持久化规则的唯一维护者。
 *
 * <p>状态不变量：仅 UNVERIFIED 用户可被邮箱验证激活；激活后必须同时满足 NORMAL 和 email_verified=true。
 */
@Service
public class UserAccountService {
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public UserAccountService(UserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserDO createPendingUser(String email, String username, String password, String nickname) {
        if (userMapper.selectForAuthByUsername(username) != null) {
            throw new BizException(ErrorCode.USERNAME_TAKEN);
        }
        if (userMapper.selectForAuthByEmail(email) != null) {
            throw new BizException(ErrorCode.EMAIL_TAKEN);
        }
        UserDO user = new UserDO();
        user.setEmail(normalizeEmail(email));
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setNickname(nickname == null || nickname.isBlank() ? username : nickname);
        user.setRole(UserRole.USER);
        user.setStatus(UserStatus.UNVERIFIED);
        user.setEmailVerified(false);
        try {
            userMapper.insert(user);
            return user;
        } catch (DuplicateKeyException exception) {
            String constraint = exception.getMostSpecificCause().getMessage();
            if (constraint != null && constraint.contains("uk_sys_user_username_lower")) {
                throw new BizException(ErrorCode.USERNAME_TAKEN);
            }
            if (constraint != null && constraint.contains("uk_sys_user_email_lower")) {
                throw new BizException(ErrorCode.EMAIL_TAKEN);
            }
            throw new BizException(ErrorCode.EMAIL_TAKEN);
        }
    }

    @Transactional
    public UserDO markEmailVerifiedAndActivate(String email) {
        UserDO user = userMapper.selectForAuthByEmail(normalizeEmail(email));
        if (user == null || user.getStatus() != UserStatus.UNVERIFIED)
            return null;
        user.setStatus(UserStatus.NORMAL);
        user.setEmailVerified(true);
        userMapper.updateById(user);
        return user;
    }

    public UserDO findForLogin(String identifier) {
        UserDO user = userMapper.selectForAuthByUsername(identifier);
        return user != null ? user : userMapper.selectForAuthByEmail(normalizeEmail(identifier));
    }

    public UserDO findById(Long id) {
        return userMapper.selectById(id);
    }

    /** 批量读取用户资料；空集合不发 SQL。 */
    public List<UserDO> findByIds(Collection<Long> ids) {
        return ids.isEmpty() ? List.of() : userMapper.selectBatchIds(ids);
    }

    public UserDO findByEmail(String email) {
        return userMapper.selectForAuthByEmail(normalizeEmail(email));
    }

    /** 编码后重置密码，激活与强制改密标记沿用原持久化语义。 */
    public void resetPassword(Long userId, String rawPassword) {
        userMapper.resetPassword(userId, passwordEncoder.encode(rawPassword));
    }

    /** 归一化后换绑邮箱；邮箱格式由调用方校验。 */
    public void changeEmail(Long userId, String email) {
        userMapper.updateEmail(userId, normalizeEmail(email));
    }

    /** 按当前状态条件迁移，返回影响行数供调用方判断并发冲突。 */
    public int transitionStatus(Long id, UserStatus currentStatus, UserStatus nextStatus) {
        return userMapper.updateAdminStatus(id, currentStatus, nextStatus);
    }

    public String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public boolean passwordMatches(UserDO user, String password) {
        return passwordEncoder.matches(password, user.getPasswordHash());
    }
}
