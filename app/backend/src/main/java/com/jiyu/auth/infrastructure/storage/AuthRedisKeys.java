package com.jiyu.auth.infrastructure.storage;

import com.jiyu.auth.domain.CodePurpose;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

/**
 * 集中定义认证域 Redis 键；键名会进入监控与日志，故不携带邮箱和令牌原文。
 */
public final class AuthRedisKeys {
    private static final String PREFIX = "jiyu:auth:";

    private AuthRedisKeys() {
    }

    public static String code(CodePurpose purpose, String email) {
        return PREFIX + "code:" + purpose.keySegment() + ":" + emailHash(email);
    }

    public static String attempts(CodePurpose purpose, String email) {
        return PREFIX + "attempts:" + purpose.keySegment() + ":" + emailHash(email);
    }

    public static String penalty(CodePurpose purpose, String email) {
        return PREFIX + "penalty:" + purpose.keySegment() + ":" + emailHash(email);
    }

    public static String cooldown(CodePurpose purpose, String email) {
        return PREFIX + "cooldown:" + purpose.keySegment() + ":" + emailHash(email);
    }

    public static String verificationDailyEmail(String email) {
        return PREFIX + "daily-code:email:" + emailHash(email);
    }

    public static String verificationDailyIp(String ip) {
        return PREFIX + "daily-code:ip:" + sha256Hex(ip == null ? "unknown" : ip);
    }

    public static String loginAccount(String identifier) {
        return PREFIX + "login:account:" + sha256Hex(identifier == null ? "unknown" : identifier);
    }

    public static String loginUser(Long userId) {
        return PREFIX + "login:user:" + userId;
    }

    public static String loginIp(String ip) {
        return PREFIX + "login:ip:" + sha256Hex(ip == null ? "unknown" : ip);
    }

    public static String refreshToken(String token) {
        return PREFIX + "refresh:token:" + sha256Hex(token);
    }

    public static String refreshUser(Long userId) {
        return refreshUserPrefix() + userId;
    }

    public static String refreshUserPrefix() {
        return PREFIX + "refresh:user:";
    }

    private static String emailHash(String email) {
        return sha256Hex(email.trim().toLowerCase(Locale.ROOT));
    }

    private static String sha256Hex(String value) {
        try {
            return java.util.HexFormat.of()
                    .formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 不可用", exception);
        }
    }
}
