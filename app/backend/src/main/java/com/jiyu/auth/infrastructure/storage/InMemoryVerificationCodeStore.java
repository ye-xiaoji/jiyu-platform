package com.jiyu.auth.infrastructure.storage;

import com.jiyu.auth.application.VerificationCodeStore;
import com.jiyu.auth.domain.CodePurpose;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * 测试专用验证码存储。
 */
@Component
@Profile("test")
public class InMemoryVerificationCodeStore implements VerificationCodeStore {
    private final Map<String, Entry> codes = new ConcurrentHashMap<>();
    private final Map<String, Instant> cooldowns = new ConcurrentHashMap<>();

    public void save(CodePurpose purpose, String email, String code, Duration ttl) {
        codes.put(key(purpose, email), new Entry(code, 0, Instant.now().plus(ttl)));
    }

    public String find(CodePurpose purpose, String email) {
        String key = key(purpose, email);
        Entry entry = codes.get(key);
        if (entry == null || entry.expiresAt().isBefore(Instant.now())) {
            codes.remove(key);
            return null;
        }
        return entry.code();
    }

    public void delete(CodePurpose purpose, String email) {
        codes.remove(key(purpose, email));
    }

    public int incrementAttempts(CodePurpose purpose, String email, Duration ttl) {
        String key = key(purpose, email);
        Entry entry = codes.get(key);
        if (entry == null)
            return 0;
        int attempts = entry.attempts() + 1;
        codes.put(key, new Entry(entry.code(), attempts, entry.expiresAt()));
        return attempts;
    }

    public boolean isCoolingDown(CodePurpose purpose, String email) {
        Instant until = cooldowns.get(key(purpose, email));
        return until != null && until.isAfter(Instant.now());
    }

    public void markCoolingDown(CodePurpose purpose, String email, Duration ttl) {
        cooldowns.put(key(purpose, email), Instant.now().plus(ttl));
    }

    private String key(CodePurpose purpose, String email) {
        return purpose.name() + ":" + email;
    }

    private record Entry(String code, int attempts, Instant expiresAt) {
    }
}
