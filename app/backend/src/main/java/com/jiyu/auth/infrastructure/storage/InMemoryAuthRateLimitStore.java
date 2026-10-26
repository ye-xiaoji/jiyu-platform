package com.jiyu.auth.infrastructure.storage;

import com.jiyu.auth.application.AuthRateLimitStore;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * 测试环境风控计数器，使用同一键锁保证与 Redis 脚本等价的原子语义。
 */
@Component
@Profile("test")
public class InMemoryAuthRateLimitStore implements AuthRateLimitStore {
    private final Map<String, Counter> counters = new ConcurrentHashMap<>();

    public boolean tryAcquire(String key, int limit, Duration window) {
        synchronized (counters) {
            Instant now = Instant.now();
            Counter current = counters.get(key);
            if (current == null || !current.expiresAt().isAfter(now)) {
                counters.put(key, new Counter(1, now.plus(window)));
                return true;
            }
            if (current.count() >= limit)
                return false;
            counters.put(key, new Counter(current.count() + 1, current.expiresAt()));
            return true;
        }
    }

    public void reset(String key) {
        counters.remove(key);
    }

    public boolean isBlocked(String key, int limit) {
        Counter current = counters.get(key);
        return current != null && current.expiresAt().isAfter(Instant.now()) && current.count() >= limit;
    }

    private record Counter(int count, Instant expiresAt) {
    }
}
