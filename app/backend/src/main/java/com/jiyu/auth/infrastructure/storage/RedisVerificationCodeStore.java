package com.jiyu.auth.infrastructure.storage;

import com.jiyu.auth.application.VerificationCodeCheck;
import com.jiyu.auth.application.VerificationCodeStore;
import com.jiyu.auth.domain.CodePurpose;
import com.jiyu.common.infrastructure.redis.RedisStringStore;
import java.time.Duration;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

/**
 * Redis 验证码存储；校验、计数、删除和惩罚窗口在一次 Lua 脚本中完成。
 */
@Component
@Profile("!test")
@RequiredArgsConstructor
public class RedisVerificationCodeStore implements VerificationCodeStore {
    private static final DefaultRedisScript<Long> VERIFY = new DefaultRedisScript<>("""
            if redis.call('GET', KEYS[3]) then return 3 end
            local saved = redis.call('GET', KEYS[1])
            if not saved then return 0 end
            if saved == ARGV[1] then
              redis.call('DEL', KEYS[1], KEYS[2], KEYS[3])
              return 1
            end
            local attempts = redis.call('INCR', KEYS[2])
            if attempts >= tonumber(ARGV[2]) then
              redis.call('SET', KEYS[3], '1', 'EX', ARGV[4])
              redis.call('DEL', KEYS[1], KEYS[2])
              return 2
            end
            redis.call('EXPIRE', KEYS[2], ARGV[3])
            return 0
            """, Long.class);

    private final RedisStringStore redis;
    private final StringRedisTemplate redisTemplate;

    public void save(CodePurpose purpose, String email, String code, Duration ttl) {
        redis.set(AuthRedisKeys.code(purpose, email), code, ttl);
        redis.delete(AuthRedisKeys.attempts(purpose, email));
    }

    public String find(CodePurpose purpose, String email) {
        return redis.get(AuthRedisKeys.code(purpose, email));
    }

    public void delete(CodePurpose purpose, String email) {
        redis.delete(AuthRedisKeys.code(purpose, email), AuthRedisKeys.attempts(purpose, email),
                AuthRedisKeys.penalty(purpose, email));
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

    public VerificationCodeCheck verifyAtomically(CodePurpose purpose, String email, String code, int maxAttempts,
            Duration codeTtl, Duration penaltyTtl) {
        Long result = redisTemplate.execute(VERIFY,
                List.of(AuthRedisKeys.code(purpose, email), AuthRedisKeys.attempts(purpose, email),
                        AuthRedisKeys.penalty(purpose, email)),
                code, Integer.toString(maxAttempts), Long.toString(Math.max(1, codeTtl.toSeconds())),
                Long.toString(Math.max(1, penaltyTtl.toSeconds())));
        if (Long.valueOf(1L).equals(result))
            return VerificationCodeCheck.SUCCESS;
        if (Long.valueOf(2L).equals(result))
            return VerificationCodeCheck.TOO_MANY_ATTEMPTS;
        if (Long.valueOf(3L).equals(result))
            return VerificationCodeCheck.PENALIZED;
        return VerificationCodeCheck.INVALID;
    }

    public boolean isPenalized(CodePurpose purpose, String email) {
        return redis.hasKey(AuthRedisKeys.penalty(purpose, email));
    }
}
