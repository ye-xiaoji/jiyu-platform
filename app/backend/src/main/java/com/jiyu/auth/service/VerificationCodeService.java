package com.jiyu.auth.service;

import com.jiyu.auth.store.VerificationCodeCheck;

import com.jiyu.auth.store.VerificationCodeStore;
import com.jiyu.auth.store.AuthRateLimitStore;
import com.jiyu.auth.mail.EmailSender;

import com.jiyu.auth.config.AuthSecurityProperties;
import com.jiyu.auth.enums.CodePurpose;
import com.jiyu.auth.store.AuthRedisKeys;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.user.service.UserAccountService;
import java.security.SecureRandom;
import java.time.Duration;
import org.springframework.stereotype.Service;

/**
 * 验证码生成、发送风控和原子校验。
 */
@Service
public class VerificationCodeService {
    private final VerificationCodeStore store;
    private final AuthRateLimitStore rateLimits;
    private final AuthSecurityProperties properties;
    private final UserAccountService users;
    private final EmailSender emailSender;
    private final AuthAuditService audit;
    private final SecureRandom random = new SecureRandom();

    public VerificationCodeService(VerificationCodeStore store, AuthRateLimitStore rateLimits,
            AuthSecurityProperties properties, UserAccountService users, EmailSender emailSender,
            AuthAuditService audit) {
        this.store = store;
        this.rateLimits = rateLimits;
        this.properties = properties;
        this.users = users;
        this.emailSender = emailSender;
        this.audit = audit;
    }

    public void send(CodePurpose purpose, String email, boolean enforceCooldown) {
        send(purpose, email, enforceCooldown, "unknown");
    }

    /**
     * 发送验证码；邮箱和 IP 共享日限，邮箱冷却按用途隔离，首次注册仍会建立冷却窗口。
     */
    public void send(CodePurpose purpose, String email, boolean enforceCooldown, String ip) {
        String normalized = users.normalizeEmail(email);
        String cooldownKey = AuthRedisKeys.cooldown(purpose, normalized);
        if (store.isPenalized(purpose, normalized)) {
            audit.record("verification_send", normalized, ip, "BLOCKED", "penalty");
            throw new BizException(ErrorCode.VERIFICATION_TOO_MANY_ATTEMPTS);
        }
        if (enforceCooldown && !rateLimits.tryAcquire(cooldownKey, 1, properties.verificationCooldown())) {
            audit.record("verification_send", normalized, ip, "BLOCKED", "cooldown");
            throw new BizException(ErrorCode.RESEND_TOO_FREQUENT);
        }
        if (!rateLimits.tryAcquire(AuthRedisKeys.verificationDailyEmail(normalized), properties.verificationDailyLimit(),
                Duration.ofDays(1))) {
            audit.record("verification_send", normalized, ip, "BLOCKED", "email_daily_limit");
            throw new BizException(ErrorCode.VERIFICATION_DAILY_LIMIT);
        }
        if (!rateLimits.tryAcquire(AuthRedisKeys.verificationDailyIp(ip), properties.verificationIpDailyLimit(),
                Duration.ofDays(1))) {
            audit.record("verification_send", normalized, ip, "BLOCKED", "ip_daily_limit");
            throw new BizException(ErrorCode.VERIFICATION_DAILY_LIMIT);
        }
        String code = "%06d".formatted(random.nextInt(1_000_000));
        store.save(purpose, normalized, code, properties.verificationTtl());
        if (!enforceCooldown)
            rateLimits.tryAcquire(cooldownKey, 1, properties.verificationCooldown());
        emailSender.sendVerificationCode(normalized, code);
        audit.record("verification_send", normalized, ip, "SUCCESS", purpose.keySegment());
    }

    public void verify(CodePurpose purpose, String email, String code) {
        verify(purpose, email, code, "unknown");
    }

    public void verify(CodePurpose purpose, String email, String code, String ip) {
        String normalized = users.normalizeEmail(email);
        VerificationCodeCheck result = store.verifyAtomically(purpose, normalized, code,
                properties.verificationMaxAttempts(), properties.verificationTtl(), properties.verificationPenalty());
        if (result == VerificationCodeCheck.SUCCESS) {
            audit.record("verification_check", normalized, ip, "SUCCESS", purpose.keySegment());
            return;
        }
        String reason = result == VerificationCodeCheck.PENALIZED ? "penalty" : "invalid_code";
        audit.record("verification_check", normalized, ip, "BLOCKED", reason);
        if (result == VerificationCodeCheck.TOO_MANY_ATTEMPTS || result == VerificationCodeCheck.PENALIZED)
            throw new BizException(ErrorCode.VERIFICATION_TOO_MANY_ATTEMPTS);
        throw new BizException(ErrorCode.VERIFICATION_CODE_INVALID);
    }
}
