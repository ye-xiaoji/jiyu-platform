package com.jiyu.auth.infrastructure.storage;

import com.jiyu.auth.application.VerificationCodeStore;
import java.time.Duration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/** Redis 验证码存储。 */
@Component
@Profile("!test")
public class RedisVerificationCodeStore implements VerificationCodeStore {
  private static final String CODE_KEY_PREFIX = "auth:code:";
  private static final String ATTEMPTS_KEY_PREFIX = "auth:attempts:";
  private static final String COOLDOWN_KEY_PREFIX = "auth:cooldown:";
  private final StringRedisTemplate redis;

  public RedisVerificationCodeStore(StringRedisTemplate redis) {
    this.redis = redis;
  }

  public void save(String email, String code, Duration ttl) {
    redis.opsForValue().set(CODE_KEY_PREFIX + email, code, ttl);
    // 新验证码代表一次新的验证周期，旧失败次数不能继续影响用户。
    redis.delete(ATTEMPTS_KEY_PREFIX + email);
  }

  public String find(String email) {
    return redis.opsForValue().get(CODE_KEY_PREFIX + email);
  }

  public void delete(String email) {
    redis.delete(CODE_KEY_PREFIX + email);
    redis.delete(ATTEMPTS_KEY_PREFIX + email);
  }

  public int incrementAttempts(String email, Duration ttl) {
    Long attempts = redis.opsForValue().increment(ATTEMPTS_KEY_PREFIX + email);
    redis.expire(ATTEMPTS_KEY_PREFIX + email, ttl);
    return attempts == null ? 0 : attempts.intValue();
  }

  public boolean isCoolingDown(String email) {
    return Boolean.TRUE.equals(redis.hasKey(COOLDOWN_KEY_PREFIX + email));
  }

  public void markCoolingDown(String email, Duration ttl) {
    redis.opsForValue().set(COOLDOWN_KEY_PREFIX + email, "1", ttl);
  }
}
