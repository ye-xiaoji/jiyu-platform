package com.jiyu.auth.application;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 管理员初始化配置。
 */
@ConfigurationProperties(prefix = "jiyu.security.admin")
public record AdminProperties(String username, String initialPassword) {
}
