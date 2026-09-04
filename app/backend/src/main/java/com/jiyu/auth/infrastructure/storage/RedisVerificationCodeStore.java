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
  private final StringRedisTemplate redis;

  public RedisVerificationCodeStore(StringRedisTemplate redis) {
    this.redis = redis;
  }

  public void save(String email, String code, Duration ttl) {
    redis.opsForValue().set("auth:code:" + email, code, ttl);
    redis.delete("auth:attempts:" + email);
  }

  public String find(String email) {
    return redis.opsForValue().get("auth:code:" + email);
  }

  public void delete(String email) {
    redis.delete("auth:code:" + email);
    redis.delete("auth:attempts:" + email);
  }

  public int incrementAttempts(String email, Duration ttl) {
    Long attempts = redis.opsForValue().increment("auth:attempts:" + email);
    redis.expire("auth:attempts:" + email, ttl);
    return attempts == null ? 0 : attempts.intValue();
  }

  public boolean isCoolingDown(String email) {
    return Boolean.TRUE.equals(redis.hasKey("auth:cooldown:" + email));
  }

  public void markCoolingDown(String email, Duration ttl) {
    redis.opsForValue().set("auth:cooldown:" + email, "1", ttl);
  }
}
