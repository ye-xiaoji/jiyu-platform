package com.jiyu.auth.infrastructure.storage;

import com.jiyu.auth.application.RefreshTokenStore;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/** Redis 刷新令牌存储。 */
@Component
@Profile("!test")
public class RedisRefreshTokenStore implements RefreshTokenStore {
  private static final String KEY_PREFIX = "auth:refresh:";
  private final StringRedisTemplate redis;

  public RedisRefreshTokenStore(StringRedisTemplate redis) {
    this.redis = redis;
  }

  public void save(String token, Long userId, Duration ttl) {
    redis.opsForValue().set(key(token), userId.toString(), ttl);
  }

  public Long findUserId(String token) {
    String value = redis.opsForValue().get(key(token));
    return value == null ? null : Long.valueOf(value);
  }

  public void delete(String token) {
    redis.delete(key(token));
  }

  private String key(String token) {
    try {
      byte[] bytes =
          MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
      StringBuilder result = new StringBuilder();
      for (byte value : bytes) result.append(String.format("%02x", value));
      return KEY_PREFIX + result;
    } catch (NoSuchAlgorithmException exception) {
      throw new IllegalStateException(exception);
    }
  }
}
