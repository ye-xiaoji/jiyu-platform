package com.jiyu.auth.infrastructure.storage;

import com.jiyu.auth.application.VerificationCodeStore;
import com.jiyu.auth.application.VerificationCodeCheck;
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
        String key = key(purpose, email);
        Entry old = codes.get(key);
        Instant penalty = old == null ? null : old.penalizedUntil();
        codes.put(key, new Entry(code, 0, penalty, Instant.now().plus(ttl)));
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
        codes.put(key, new Entry(entry.code(), attempts, entry.penalizedUntil(), entry.expiresAt()));
        return attempts;
    }

    public boolean isCoolingDown(CodePurpose purpose, String email) {
        Instant until = cooldowns.get(key(purpose, email));
        return until != null && until.isAfter(Instant.now());
    }

    public void markCoolingDown(CodePurpose purpose, String email, Duration ttl) {
        cooldowns.put(key(purpose, email), Instant.now().plus(ttl));
    }

    public VerificationCodeCheck verifyAtomically(CodePurpose purpose, String email, String code, int maxAttempts,
            Duration codeTtl, Duration penaltyTtl) {
        String key = key(purpose, email);
        synchronized (codes) {
            Instant now = Instant.now();
            Entry entry = codes.get(key);
            if (entry == null || !entry.expiresAt().isAfter(now)) {
                codes.remove(key);
                return VerificationCodeCheck.INVALID;
            }
            if (entry.penalizedUntil() != null && entry.penalizedUntil().isAfter(now))
                return VerificationCodeCheck.PENALIZED;
            if (entry.code().equals(code)) {
                codes.remove(key);
                return VerificationCodeCheck.SUCCESS;
            }
            int attempts = entry.attempts() + 1;
            if (attempts >= maxAttempts) {
                codes.put(key, new Entry(entry.code(), attempts, now.plus(penaltyTtl), entry.expiresAt()));
                return VerificationCodeCheck.TOO_MANY_ATTEMPTS;
            }
            codes.put(key, new Entry(entry.code(), attempts, null, entry.expiresAt()));
            return VerificationCodeCheck.INVALID;
        }
    }

    public boolean isPenalized(CodePurpose purpose, String email) {
        Entry entry = codes.get(key(purpose, email));
        return entry != null && entry.penalizedUntil() != null && entry.penalizedUntil().isAfter(Instant.now());
    }

    private String key(CodePurpose purpose, String email) {
        return purpose.name() + ":" + email;
    }

    private record Entry(String code, int attempts, Instant penalizedUntil, Instant expiresAt) {
    }
}
