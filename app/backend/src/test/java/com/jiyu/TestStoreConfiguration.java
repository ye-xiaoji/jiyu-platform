package com.jiyu;

import com.jiyu.ai.store.InMemoryAiQuotaStore;
import com.jiyu.auth.store.InMemoryAuthRateLimitStore;
import com.jiyu.auth.store.InMemoryRefreshTokenStore;
import com.jiyu.auth.store.InMemoryVerificationCodeStore;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/** 测试 profile 使用内存存储替身，避免集成测试依赖真实 Redis。 */
@TestConfiguration(proxyBeanMethods = false)
public class TestStoreConfiguration {
    @Bean
    InMemoryAuthRateLimitStore authRateLimitStore() {
        return new InMemoryAuthRateLimitStore();
    }

    @Bean
    InMemoryRefreshTokenStore refreshTokenStore() {
        return new InMemoryRefreshTokenStore();
    }

    @Bean
    InMemoryVerificationCodeStore verificationCodeStore() {
        return new InMemoryVerificationCodeStore();
    }

    @Bean
    InMemoryAiQuotaStore aiQuotaStore() {
        return new InMemoryAiQuotaStore();
    }
}
