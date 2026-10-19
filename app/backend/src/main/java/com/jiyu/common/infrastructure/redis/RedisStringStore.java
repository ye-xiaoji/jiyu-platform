package com.jiyu.common.infrastructure.redis;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Redis 字符串/集合操作门面：业务类统一经由本类访问 Redis，<b>禁止直接注入 StringRedisTemplate</b>。
 *
 * <p>门面存在的意义是把两条纪律集中到一处强制执行：<b>每个键必须显式 TTL</b>（{@link #requireTtl} 拒绝空与非正，
 * 防止"索引键永不过期"式的泄漏）与<b>只使用字符串序列化</b>（默认序列化器一旦变更，既有键全部失配）。 键名必须遵循 <code>jiyu:{domain}:{entity}:…
 * </code> 模板且可变段定长化，键名一旦上线即视为接口。
 */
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
        if (keys.length > 0)
            redis.delete(List.of(keys));
    }

    public boolean hasKey(String key) {
        return Boolean.TRUE.equals(redis.hasKey(key));
    }

    /**
     * 自增并续期：AI 每日配额使用；"先增后设 TTL"非原子，但首次自增会创建键，TTL 立即补齐，窗口可忽略。
     */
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
        if (!keys.isEmpty())
            redis.delete(keys);
    }

    private Duration requireTtl(Duration ttl) {
        Objects.requireNonNull(ttl, "Redis TTL 不能为空");
        if (ttl.isZero() || ttl.isNegative())
            throw new IllegalArgumentException("Redis TTL 必须为正数");
        return ttl;
    }
}
