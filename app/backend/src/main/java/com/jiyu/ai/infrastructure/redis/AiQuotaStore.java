package com.jiyu.ai.infrastructure.redis;

import java.time.Duration;
import java.time.LocalDate;

/**
 * AI 每日额度计数存储抽象；生产实现使用 Redis，测试实现不访问外部 Redis。
 */
public interface AiQuotaStore {
    long increment(Long userId, LocalDate date, Duration ttl);

    long current(Long userId, LocalDate date);
}
