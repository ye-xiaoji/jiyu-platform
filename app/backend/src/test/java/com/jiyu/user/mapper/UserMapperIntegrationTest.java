package com.jiyu.user.mapper;

import com.jiyu.user.entity.UserDO;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.jiyu.AbstractIntegrationTest;
import com.jiyu.user.enums.UserRole;
import com.jiyu.user.enums.UserStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;

class UserMapperIntegrationTest extends AbstractIntegrationTest {
    private final UserMapper userMapper;

    @Autowired
    UserMapperIntegrationTest(UserMapper userMapper) {
        this.userMapper = userMapper;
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
