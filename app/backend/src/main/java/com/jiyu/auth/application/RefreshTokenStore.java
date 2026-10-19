package com.jiyu.auth.application;

import java.time.Duration;

/**
 * 刷新令牌存储抽象。
 */
public interface RefreshTokenStore {
    void save(String token, Long userId, Duration ttl);

    Long findUserId(String token);

    void delete(String token);

    void deleteAllForUser(Long userId);
}
