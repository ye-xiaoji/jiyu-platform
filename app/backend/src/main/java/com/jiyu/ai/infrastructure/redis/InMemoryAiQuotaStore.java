package com.jiyu.ai.infrastructure.redis;

import java.time.Duration;
import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * 测试专用 AI 额度计数，避免自动化测试依赖 Redis。
 */
@Component
@Profile("test")
public class InMemoryAiQuotaStore implements AiQuotaStore {
    private final Map<String, Long> values = new ConcurrentHashMap<>();

    @Override
    public long increment(Long userId, LocalDate date, Duration ttl) {
        return values.merge(AiRedisKeys.quota(userId, date), 1L, Long::sum);
    }

    @Override
    public long current(Long userId, LocalDate date) {
        return values.getOrDefault(AiRedisKeys.quota(userId, date), 0L);
    }
}
