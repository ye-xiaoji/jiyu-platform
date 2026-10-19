package com.jiyu.ai.infrastructure.redis;

import com.jiyu.common.infrastructure.redis.RedisStringStore;
import java.time.Duration;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Redis AI 每日额度计数。
 */
@Component
@Profile("!test")
@RequiredArgsConstructor
public class RedisAiQuotaStore implements AiQuotaStore {
    private final RedisStringStore redis;

    @Override
    public long increment(Long userId, LocalDate date, Duration ttl) {
        Long value = redis.incrementAndExpire(AiRedisKeys.quota(userId, date), ttl);
        return value == null ? 0 : value;
    }

    @Override
    public long current(Long userId, LocalDate date) {
        String value = redis.get(AiRedisKeys.quota(userId, date));
        return value == null ? 0 : Long.parseLong(value);
    }
}
