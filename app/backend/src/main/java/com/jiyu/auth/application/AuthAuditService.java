package com.jiyu.auth.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 认证审计日志。只记录不可逆标识摘要和结果，不记录密码、验证码或任何令牌原文。
 */
@Component
@Slf4j
public class AuthAuditService {
    public void record(String event, String identifier, String ip, String outcome, String reason) {
        log.info("auth_audit event={} identifierHash={} ip={} outcome={} reason={}", event, digest(identifier),
                safe(ip), outcome, safe(reason));
    }

    private String digest(String value) {
        if (value == null || value.isBlank())
            return "-";
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.trim().toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 不可用", exception);
        }
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "-" : value.replaceAll("[\\r\\n\\t]", "_");
    }
}
