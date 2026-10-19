package com.jiyu.common.security;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT 配置。生产环境必须通过环境变量覆盖 secret。
 */
@ConfigurationProperties(prefix = "jiyu.security.jwt")
public record JwtProperties(String secret, Duration accessTtl, Duration refreshTtl) {
}
