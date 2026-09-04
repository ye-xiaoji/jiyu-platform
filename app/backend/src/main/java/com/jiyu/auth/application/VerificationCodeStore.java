package com.jiyu.auth.application;

import java.time.Duration;

/** 邮箱验证码存储抽象。 */
public interface VerificationCodeStore {
  void save(String email, String code, Duration ttl);

  String find(String email);

  void delete(String email);

  int incrementAttempts(String email, Duration ttl);

  boolean isCoolingDown(String email);

  void markCoolingDown(String email, Duration ttl);
}
