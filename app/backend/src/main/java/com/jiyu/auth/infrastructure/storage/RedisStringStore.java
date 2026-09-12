package com.jiyu.auth.infrastructure.storage;

import java.time.Duration;
import java.util.Collection;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/** 认证域 Redis 字符串/集合操作门面；写入 TTL 必须由调用方显式传入。 */
@Component
@RequiredArgsConstructor
public class RedisStringStore {
  private final StringRedisTemplate redis;

  public void set(String key, String value, Duration ttl) {
    redis.opsForValue().set(key, value, requireTtl(ttl));
  }

  public String get(String key) {
    return redis.opsForValue().get(key);
  }

  public void delete(String... keys) {
    if (keys.length > 0) redis.delete(java.util.List.of(keys));
  }

  public boolean hasKey(String key) {
    return Boolean.TRUE.equals(redis.hasKey(key));
  }

  public Long incrementAndExpire(String key, Duration ttl) {
    Duration validTtl = requireTtl(ttl);
    Long value = redis.opsForValue().increment(key);
    redis.expire(key, validTtl);
    return value;
  }

  public void addToSet(String key, String member, Duration ttl) {
    Duration validTtl = requireTtl(ttl);
    redis.opsForSet().add(key, member);
    redis.expire(key, validTtl);
  }

  public void removeFromSet(String key, String member) {
    redis.opsForSet().remove(key, member);
  }

  public Set<String> membersOfSet(String key) {
    return redis.opsForSet().members(key);
  }

  public void deleteKeys(Collection<String> keys) {
    if (!keys.isEmpty()) redis.delete(keys);
  }

  private Duration requireTtl(Duration ttl) {
    Objects.requireNonNull(ttl, "Redis TTL 不能为空");
    if (ttl.isZero() || ttl.isNegative()) throw new IllegalArgumentException("Redis TTL 必须为正数");
    return ttl;
  }
}
