package com.jiyu.auth.infrastructure.storage;

import com.jiyu.auth.application.VerificationCodeStore;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** 测试专用验证码存储。 */
@Component
@Profile("test")
public class InMemoryVerificationCodeStore implements VerificationCodeStore {
  private final Map<String, Entry> codes = new ConcurrentHashMap<>();
  private final Map<String, Instant> cooldowns = new ConcurrentHashMap<>();

  public void save(String email, String code, Duration ttl) {
    codes.put(email, new Entry(code, 0, Instant.now().plus(ttl)));
  }

  public String find(String email) {
    Entry entry = codes.get(email);
    if (entry == null || entry.expiresAt().isBefore(Instant.now())) {
      codes.remove(email);
      return null;
    }
    return entry.code();
  }

  public void delete(String email) {
    codes.remove(email);
  }

  public int incrementAttempts(String email, Duration ttl) {
    Entry entry = codes.get(email);
    if (entry == null) return 0;
    int attempts = entry.attempts() + 1;
    codes.put(email, new Entry(entry.code(), attempts, entry.expiresAt()));
    return attempts;
  }

  public boolean isCoolingDown(String email) {
    Instant until = cooldowns.get(email);
    return until != null && until.isAfter(Instant.now());
  }

  public void markCoolingDown(String email, Duration ttl) {
    cooldowns.put(email, Instant.now().plus(ttl));
  }

  private record Entry(String code, int attempts, Instant expiresAt) {}
}
