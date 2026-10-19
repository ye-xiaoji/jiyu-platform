package com.jiyu.ai.infrastructure.redis;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * AI Redis 键集中定义；只使用用户 ID 和日期，不写入邮箱等 PII。
 */
public final class AiRedisKeys {
    private AiRedisKeys() {
    }

    public static String quota(Long userId, LocalDate date) {
        return "jiyu:ai:quota:" + userId + ":" + date.format(DateTimeFormatter.BASIC_ISO_DATE);
    }
}
