package com.jiyu.auth.infrastructure.storage;

import com.jiyu.auth.application.RefreshTokenStore;
import com.jiyu.common.infrastructure.redis.RedisStringStore;
import java.time.Duration;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Redis 刷新令牌存储。
 */
@Component
@Profile("!test")
@RequiredArgsConstructor
public class RedisRefreshTokenStore implements RefreshTokenStore {
    private final RedisStringStore redis;

    public void save(String token, Long userId, Duration ttl) {
        String tokenKey = AuthRedisKeys.refreshToken(token);
        redis.set(tokenKey, userId.toString(), ttl);
        redis.addToSet(AuthRedisKeys.refreshUser(userId), tokenKey, ttl);
    }

    public Long findUserId(String token) {
        String value = redis.get(AuthRedisKeys.refreshToken(token));
        return value == null ? null : Long.valueOf(value);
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
