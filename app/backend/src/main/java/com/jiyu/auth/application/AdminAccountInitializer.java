package com.jiyu.auth.application;

import com.jiyu.user.application.UserAccountService;
import com.jiyu.user.domain.UserRole;
import com.jiyu.user.domain.UserStatus;
import com.jiyu.user.infrastructure.persistence.UserDO;
import com.jiyu.user.infrastructure.persistence.UserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** 开发/生产启动时按环境变量幂等创建管理员。 */
@Component
@Profile("!test")
public class AdminAccountInitializer implements ApplicationRunner {
  private static final Logger log = LoggerFactory.getLogger(AdminAccountInitializer.class);
  private final AdminProperties properties;
  private final UserMapper mapper;
  private final UserAccountService users;
  private final org.springframework.security.crypto.password.PasswordEncoder encoder;

  public AdminAccountInitializer(
      AdminProperties properties,
      UserMapper mapper,
      UserAccountService users,
      org.springframework.security.crypto.password.PasswordEncoder encoder) {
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
    if (mapper.selectForAuthByUsername(properties.username()) != null) return;
    UserDO admin = new UserDO();
    admin.setUsername(properties.username());
    admin.setEmail(properties.username() + "@local.invalid");
    admin.setPasswordHash(encoder.encode(properties.initialPassword()));
    admin.setNickname(properties.username());
    admin.setRole(UserRole.ADMIN);
    admin.setStatus(UserStatus.NORMAL);
    admin.setEmailVerified(true);
    mapper.insert(admin);
    log.info("管理员账号 {} 初始化完成", properties.username());
  }
}
