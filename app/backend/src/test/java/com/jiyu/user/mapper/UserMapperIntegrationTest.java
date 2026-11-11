package com.jiyu.user.mapper;

import com.jiyu.user.entity.UserDO;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.jiyu.AbstractIntegrationTest;
import com.jiyu.user.enums.UserRole;
import com.jiyu.user.enums.UserStatus;
import com.jiyu.user.service.UserAccountService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;

class UserMapperIntegrationTest extends AbstractIntegrationTest {
    private final UserMapper userMapper;
    private final UserAccountService users;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    UserMapperIntegrationTest(UserMapper userMapper, UserAccountService users, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Test
    @Transactional
    void insertShouldFillIdentityEnumsAuditFieldsAndVersion() {
        UserDO user = newUser("mapper-user", "mapper@example.com");

        userMapper.insert(user);

        assertThat(user.getId()).isNotNull();
        UserDO saved = userMapper.selectById(user.getId());
        assertThat(saved).isNotNull();
        assertThat(saved.getRole()).isEqualTo(UserRole.USER);
        assertThat(saved.getStatus()).isEqualTo(UserStatus.NORMAL);
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
        assertThat(saved.getVersion()).isZero();
    }

    @Test
    @Transactional
    void duplicateUsernameShouldRaiseDuplicateKeyException() {
        userMapper.insert(newUser("duplicate-user", "one@example.com"));

        assertThrows(DuplicateKeyException.class,
                () -> userMapper.insert(newUser("duplicate-user", "two@example.com")));
    }

    @Test
    @Transactional
    void accountWritesPreservePasswordEmailAndConditionalStatusSemantics() {
        UserDO user = newUser("account-write", "account-write@example.com");
        user.setStatus(UserStatus.UNVERIFIED);
        user.setEmailVerified(false);
        user.setMustChangePassword(true);
        userMapper.insert(user);

        users.resetPassword(user.getId(), "New-password-123!");
        UserDO reset = users.findById(user.getId());
        assertThat(passwordEncoder.matches("New-password-123!", reset.getPasswordHash())).isTrue();
        assertThat(reset.getPasswordHash()).isNotEqualTo("New-password-123!");
        assertThat(reset.getStatus()).isEqualTo(UserStatus.NORMAL);
        assertThat(reset.getEmailVerified()).isTrue();
        assertThat(reset.getMustChangePassword()).isFalse();

        users.changeEmail(user.getId(), "  Updated-Account@Example.COM  ");
        UserDO changed = users.findById(user.getId());
        assertThat(changed.getEmail()).isEqualTo("updated-account@example.com");
        assertThat(changed.getEmailVerified()).isTrue();
        assertThat(changed.getPasswordHash()).isEqualTo(reset.getPasswordHash());

        assertThat(users.transitionStatus(user.getId(), UserStatus.NORMAL, UserStatus.DISABLED)).isEqualTo(1);
        assertThat(users.findById(user.getId()).getStatus()).isEqualTo(UserStatus.DISABLED);
        assertThat(users.transitionStatus(user.getId(), UserStatus.NORMAL, UserStatus.DISABLED)).isZero();
        assertThat(users.transitionStatus(user.getId(), UserStatus.DISABLED, UserStatus.NORMAL)).isEqualTo(1);
        assertThat(users.findById(user.getId()).getStatus()).isEqualTo(UserStatus.NORMAL);
    }

    private UserDO newUser(String username, String email) {
        UserDO user = new UserDO();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash("encoded-password");
        user.setNickname("测试用户");
        user.setRole(UserRole.USER);
        user.setStatus(UserStatus.NORMAL);
        user.setEmailVerified(true);
        return user;
    }
}
