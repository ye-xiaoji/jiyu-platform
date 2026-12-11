package com.jiyu.common.security;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 内部服务互调密钥配置。
 *
 * <p>与 AI 服务的出站密钥同源（同一个环境变量注入两个方向），但两者分属不同方向：
 * 这里的密钥用于校验"外部服务调用本服务"，{@code jiyu.ai.python-internal-secret} 用于本服务调用外部服务。
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "jiyu.internal")
public class InternalAuthProperties {
    private String secret = "";
}
