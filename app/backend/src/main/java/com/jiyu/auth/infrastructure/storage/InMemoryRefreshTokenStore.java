package com.jiyu.auth.infrastructure.storage;

import com.jiyu.auth.application.RefreshTokenStore;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * 测试专用刷新令牌存储。
 */
@Component
@Profile("test")
public class InMemoryRefreshTokenStore implements RefreshTokenStore {
    private final Map<String, Entry> values = new ConcurrentHashMap<>();

    public void save(String token, Long userId, Duration ttl) {
        values.put(token, new Entry(userId, Instant.now().plus(ttl)));
    }

    public Long findUserId(String token) {
        Entry entry = values.get(token);
        if (entry == null || entry.expiresAt().isBefore(Instant.now())) {
            values.remove(token);
            return null;
        }
        return entry.userId();
    }

    public Long consume(String token) {
        Entry entry = values.remove(token);
        if (entry == null || entry.expiresAt().isBefore(Instant.now()))
            return null;
        return entry.userId();
    }

    public void delete(String token) {
        values.remove(token);
    }

    public void deleteAllForUser(Long userId) {
        values.entrySet().removeIf(entry -> entry.getValue().userId().equals(userId));
    }

    private record Entry(Long userId, Instant expiresAt) {
    }
}
