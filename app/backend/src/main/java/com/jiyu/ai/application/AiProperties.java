package com.jiyu.ai.application;

import java.time.Duration;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * AI 业务边界配置；模型连接仍由 spring.ai.openai 负责。
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "jiyu.ai")
public class AiProperties {
    private String provider = "mimo";
    private String model = "mimo-v2.5";
    private int dailyQuota = 20;
    private int messageMaxLength = 2000;
    private int sessionMessageMax = 50;
    private Duration readTimeout = Duration.ofSeconds(75);
}
