package com.jiyu.auth.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** 验证码邮件通道配置；默认保留开发环境的控制台发送。 */
@Data
@ConfigurationProperties(prefix = "jiyu.auth.mail")
public class AuthMailProperties {
    private boolean enabled = false;
    private String from = "";
}
