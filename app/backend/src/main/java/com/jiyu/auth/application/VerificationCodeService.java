package com.jiyu.auth.application;

import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.user.application.UserAccountService;
import java.security.SecureRandom;
import java.time.Duration;
import org.springframework.stereotype.Service;

/** 验证码生成、冷却和失败次数控制。 */
@Service
public class VerificationCodeService {
  private static final Duration CODE_TTL = Duration.ofMinutes(10);
  private static final Duration COOLDOWN = Duration.ofSeconds(60);
  private final VerificationCodeStore store;
  private final UserAccountService users;
  private final EmailSender emailSender;
  private final SecureRandom random = new SecureRandom();

  public VerificationCodeService(
      VerificationCodeStore store, UserAccountService users, EmailSender emailSender) {
    this.store = store;
    this.users = users;
    this.emailSender = emailSender;
  }

  public void send(String email, boolean enforceCooldown) {
    String normalized = users.normalizeEmail(email);
    if (enforceCooldown && store.isCoolingDown(normalized))
      throw new BizException(ErrorCode.RESEND_TOO_FREQUENT);
    String code = "%06d".formatted(random.nextInt(1_000_000));
    store.save(normalized, code, CODE_TTL);
    store.markCoolingDown(normalized, COOLDOWN);
    emailSender.sendVerificationCode(normalized, code);
  }

  public void verify(String email, String code) {
    String normalized = users.normalizeEmail(email);
    String saved = store.find(normalized);
    if (saved == null) throw new BizException(ErrorCode.VERIFICATION_CODE_INVALID);
    if (!saved.equals(code)) {
      if (store.incrementAttempts(normalized, CODE_TTL) >= 5) store.delete(normalized);
      throw new BizException(ErrorCode.VERIFICATION_CODE_INVALID);
    }
    store.delete(normalized);
  }
}
