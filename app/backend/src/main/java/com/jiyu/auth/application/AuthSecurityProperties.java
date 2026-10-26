package com.jiyu.auth.application;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 认证风控配置。所有限流均按 Redis 键执行，集群实例共享同一套窗口。
 */
@ConfigurationProperties(prefix = "jiyu.security.auth")
public record AuthSecurityProperties(Duration verificationTtl, Duration verificationCooldown,
        Duration verificationPenalty, int verificationMaxAttempts, int verificationDailyLimit,
        int verificationIpDailyLimit, Duration loginFailureWindow, int loginMaxFailures, Duration loginIpWindow,
        int loginIpMaxFailures) {
}
