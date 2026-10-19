package com.jiyu.auth.application;

import com.jiyu.user.application.UserAccountService;
import com.jiyu.user.domain.UserRole;
import com.jiyu.user.domain.UserStatus;
import com.jiyu.user.infrastructure.persistence.UserDO;
import com.jiyu.user.infrastructure.persistence.UserMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 开发/生产启动时按环境变量幂等创建管理员。
 *
 * <p>幂等策略：用户名已存在即跳过，<b>不覆盖密码与状态</b>——多实例同时启动或反复重启都不会重复创建，也不会把运维改过的密码重置。
 * 初始密码留空则整个初始化跳过（生产可用环境变量关掉默认入口）；新管理员带 mustChangePassword 标记，首登强制改密。 测试 profile
 * 不运行（@Profile("!test")），隔离测试库的账号由脚本显式管理。
 */
@Component
@Profile("!test")
@Slf4j
public class AdminAccountInitializer implements ApplicationRunner {
    private final AdminProperties properties;
    private final UserMapper mapper;
    private final UserAccountService users;
    private final PasswordEncoder encoder;

    public AdminAccountInitializer(AdminProperties properties, UserMapper mapper, UserAccountService users,
            PasswordEncoder encoder) {
        this.properties = properties;
        this.mapper = mapper;
        this.users = users;
        this.encoder = encoder;
    }

    public void run(ApplicationArguments args) {
        if (properties.initialPassword() == null || properties.initialPassword().isBlank()) {
            log.warn("未设置 ADMIN_INITIAL_PASSWORD，跳过管理员初始化");
            return;
        }
        if (mapper.selectForAuthByUsername(properties.username()) != null)
            return;
        UserDO admin = new UserDO();
        admin.setUsername(properties.username());
        admin.setEmail(properties.username() + "@local.invalid");
        admin.setPasswordHash(encoder.encode(properties.initialPassword()));
        admin.setNickname(properties.username());
        admin.setRole(UserRole.ADMIN);
        admin.setStatus(UserStatus.NORMAL);
        admin.setEmailVerified(true);
        admin.setMustChangePassword(true);
        mapper.insert(admin);
        log.info("管理员账号 {} 初始化完成", properties.username());
    }
}
