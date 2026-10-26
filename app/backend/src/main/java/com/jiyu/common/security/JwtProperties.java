package com.jiyu.common.security;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * RS256 JWT 配置。生产环境必须通过环境变量注入 PEM 公私钥，私钥不能进入代码仓库。
 */
@ConfigurationProperties(prefix = "jiyu.security.jwt")
public record JwtProperties(String privateKey, String publicKey, String issuer, String audience, String keyId,
        Duration accessTtl, Duration refreshTtl) {
}
