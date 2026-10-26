package com.jiyu.auth.infrastructure.storage;

import com.jiyu.auth.application.AuthRateLimitStore;
import java.time.Duration;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

/**
 * Redis 风控计数器；INCR 与首次 EXPIRE 在同一 Lua 脚本内完成，避免并发窗口绕过限制。
 */
@Component
@Profile("!test")
@RequiredArgsConstructor
public class RedisAuthRateLimitStore implements AuthRateLimitStore {
    private static final DefaultRedisScript<Long> ACQUIRE = new DefaultRedisScript<>("""
            local current = redis.call('INCR', KEYS[1])
            if current == 1 then
              redis.call('EXPIRE', KEYS[1], ARGV[2])
            end
            if current > tonumber(ARGV[1]) then
              return 0
            end
            return 1
            """, Long.class);

    private final StringRedisTemplate redis;

    public boolean tryAcquire(String key, int limit, Duration window) {
        Long result = redis.execute(ACQUIRE, List.of(key), Integer.toString(limit),
                Long.toString(Math.max(1, window.toSeconds())));
        return Long.valueOf(1L).equals(result);
    }

    public void reset(String key) {
        redis.delete(key);
    }

    public boolean isBlocked(String key, int limit) {
        String current = redis.opsForValue().get(key);
        try {
            return current != null && Long.parseLong(current) >= limit;
        } catch (NumberFormatException exception) {
            return true;
        }
    }
}
