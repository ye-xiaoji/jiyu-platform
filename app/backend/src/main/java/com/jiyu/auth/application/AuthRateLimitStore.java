package com.jiyu.auth.application;

import java.time.Duration;

/**
 * 认证风控计数器；实现必须保证递增和首次设置 TTL 的原子性。
 */
public interface AuthRateLimitStore {
    boolean tryAcquire(String key, int limit, Duration window);

    boolean isBlocked(String key, int limit);

    void reset(String key);
}
