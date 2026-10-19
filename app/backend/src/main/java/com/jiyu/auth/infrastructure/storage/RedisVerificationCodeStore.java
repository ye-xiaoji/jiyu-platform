package com.jiyu.auth.infrastructure.storage;

import com.jiyu.auth.application.VerificationCodeStore;
import com.jiyu.auth.domain.CodePurpose;
import com.jiyu.common.infrastructure.redis.RedisStringStore;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Redis 验证码存储。
 */
@Component
@Profile("!test")
@RequiredArgsConstructor
public class RedisVerificationCodeStore implements VerificationCodeStore {
    private final RedisStringStore redis;

    public void save(CodePurpose purpose, String email, String code, Duration ttl) {
        redis.set(AuthRedisKeys.code(purpose, email), code, ttl);
        // 新验证码代表一次新的验证周期，旧失败次数不能继续影响用户。
        redis.delete(AuthRedisKeys.attempts(purpose, email));
    }

    public String find(CodePurpose purpose, String email) {
        return redis.get(AuthRedisKeys.code(purpose, email));
    }

    public void delete(CodePurpose purpose, String email) {
        redis.delete(AuthRedisKeys.code(purpose, email), AuthRedisKeys.attempts(purpose, email));
    }

    public int incrementAttempts(CodePurpose purpose, String email, Duration ttl) {
        Long attempts = redis.incrementAndExpire(AuthRedisKeys.attempts(purpose, email), ttl);
        return attempts == null ? 0 : attempts.intValue();
    }

    public boolean isCoolingDown(CodePurpose purpose, String email) {
        return redis.hasKey(AuthRedisKeys.cooldown(purpose, email));
    }

    public void markCoolingDown(CodePurpose purpose, String email, Duration ttl) {
        redis.set(AuthRedisKeys.cooldown(purpose, email), "1", ttl);
    }
}
