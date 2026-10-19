package com.jiyu.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.jiyu.auth.application.AdminAccountInitializer;
import com.jiyu.auth.application.AdminProperties;
import com.jiyu.user.application.UserAccountService;
import com.jiyu.user.infrastructure.persistence.UserDO;
import com.jiyu.user.infrastructure.persistence.UserMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 管理员初始化只验证环境密码来源与首次改密标记，不触碰测试数据库。
 */
@ExtendWith(MockitoExtension.class)
class AdminAccountInitializerTest {
    @Mock
    private UserMapper mapper;
    @Mock
    private UserAccountService users;
    @Mock
    private PasswordEncoder encoder;

    @Test
    void initializedAdminMustChangePasswordWithoutPersistingInitialPassword() {
        when(mapper.selectForAuthByUsername("admin")).thenReturn(null);
        when(encoder.encode(anyString())).thenReturn("encoded");
        AdminAccountInitializer initializer = new AdminAccountInitializer(new AdminProperties("admin", "EnvOnlyPass1"),
                mapper, users, encoder);

        initializer.run(null);

        ArgumentCaptor<UserDO> captor = ArgumentCaptor.forClass(UserDO.class);
        verify(mapper).insert(captor.capture());
        UserDO admin = captor.getValue();
        assertThat(admin.getMustChangePassword()).isTrue();
        assertThat(admin.getPasswordHash()).isEqualTo("encoded");
    }
}
