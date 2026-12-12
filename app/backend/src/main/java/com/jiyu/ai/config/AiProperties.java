package com.jiyu.ai.config;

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
    private String engine = "java";
    private String pythonBaseUrl = "http://localhost:8000";
    private String pythonInternalSecret = "";
    private Duration pythonConnectTimeout = Duration.ofSeconds(3);
    private Duration pythonReadTimeout = Duration.ofSeconds(70);
    private String provider = "mimo";
    private String model = "mimo-v2.6-flash";
    private int dailyQuota = 20;
    private int messageMaxLength = 2000;
    private int sessionMessageMax = 50;
    private Duration readTimeout = Duration.ofSeconds(75);
}
