package com.jiyu.media.infrastructure;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 媒体模块配置。
 */
@Configuration
@EnableConfigurationProperties(MediaProperties.class)
public class MediaConfiguration {
}
