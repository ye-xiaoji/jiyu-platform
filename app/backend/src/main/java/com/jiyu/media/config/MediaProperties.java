package com.jiyu.media.config;

import java.time.Duration;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

/**
 * 媒体存储与校验配置。
 */
@Data
@ConfigurationProperties(prefix = "jiyu.media")
public class MediaProperties {
    private String root = "var/media";
    private String storage = "local";
    private String s3Endpoint = "";
    private String s3Bucket = "";
    private String s3AccessKey = "";
    private String s3SecretKey = "";
    private String s3Region = "us-east-1";
    private String webBaseUrl = "http://localhost:5173";
    private DataSize imageMaxSize = DataSize.ofMegabytes(5);
    private DataSize videoMaxSize = DataSize.ofMegabytes(50);
    private long maxPixels = 50_000_000L;
    private Duration orphanGracePeriod = Duration.ofHours(24);
}
