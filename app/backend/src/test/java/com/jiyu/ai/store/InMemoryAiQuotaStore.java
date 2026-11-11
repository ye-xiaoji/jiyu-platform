package com.jiyu.ai.store;

import java.time.Duration;
import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 测试专用 AI 额度计数，避免自动化测试依赖 Redis。
 */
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
