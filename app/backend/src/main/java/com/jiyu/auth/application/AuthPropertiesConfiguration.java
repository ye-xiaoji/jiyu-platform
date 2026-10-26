package com.jiyu.auth.application;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 注册 auth 模块配置属性。
 */
@Configuration
@EnableConfigurationProperties({ AdminProperties.class, AuthSecurityProperties.class })
public class AuthPropertiesConfiguration {
}
