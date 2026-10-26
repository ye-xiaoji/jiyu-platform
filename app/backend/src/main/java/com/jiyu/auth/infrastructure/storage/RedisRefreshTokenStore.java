package com.jiyu.auth.infrastructure.storage;

import com.jiyu.auth.application.RefreshTokenStore;
import com.jiyu.common.infrastructure.redis.RedisStringStore;
import java.time.Duration;
import java.util.Set;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Redis 刷新令牌存储。
 */
@Component
@Profile("!test")
@RequiredArgsConstructor
public class RedisRefreshTokenStore implements RefreshTokenStore {
    private static final DefaultRedisScript<String> CONSUME = new DefaultRedisScript<>("""
            local userId = redis.call('GET', KEYS[1])
            if not userId then return 0 end
            redis.call('DEL', KEYS[1])
            redis.call('SREM', ARGV[1] .. userId, KEYS[1])
            return userId
            """, String.class);

    private final RedisStringStore redis;
    private final StringRedisTemplate redisTemplate;

    public void save(String token, Long userId, Duration ttl) {
        String tokenKey = AuthRedisKeys.refreshToken(token);
        redis.set(tokenKey, userId.toString(), ttl);
        redis.addToSet(AuthRedisKeys.refreshUser(userId), tokenKey, ttl);
    }

    public Long findUserId(String token) {
        String value = redis.get(AuthRedisKeys.refreshToken(token));
        return value == null ? null : Long.valueOf(value);
    }

    public Long consume(String token) {
        String tokenKey = AuthRedisKeys.refreshToken(token);
        String result = redisTemplate.execute(CONSUME, List.of(tokenKey), AuthRedisKeys.refreshUserPrefix());
        return result == null || "0".equals(result) ? null : Long.valueOf(result);
    }

    public void delete(String token) {
        Long userId = findUserId(token);
        String tokenKey = AuthRedisKeys.refreshToken(token);
        redis.delete(tokenKey);
        if (userId != null)
            redis.removeFromSet(AuthRedisKeys.refreshUser(userId), tokenKey);
    }

    public void deleteAllForUser(Long userId) {
        Set<String> tokenKeys = redis.membersOfSet(AuthRedisKeys.refreshUser(userId));
        if (tokenKeys != null)
            redis.deleteKeys(tokenKeys);
        redis.delete(AuthRedisKeys.refreshUser(userId));
    }
}
