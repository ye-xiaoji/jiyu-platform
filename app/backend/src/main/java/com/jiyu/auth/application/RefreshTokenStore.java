package com.jiyu.auth.application;

import java.time.Duration;

/**
 * 刷新令牌存储抽象。
 */
public interface RefreshTokenStore {
    void save(String token, Long userId, Duration ttl);

    Long findUserId(String token);

    /**
     * 原子消费刷新令牌：返回所属用户并立即撤销，重复消费必须返回 null。
     */
    Long consume(String token);

    void delete(String token);

    void deleteAllForUser(Long userId);
}
