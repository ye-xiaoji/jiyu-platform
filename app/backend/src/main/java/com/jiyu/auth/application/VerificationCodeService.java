package com.jiyu.auth.application;

import com.jiyu.auth.domain.CodePurpose;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.user.application.UserAccountService;
import java.security.SecureRandom;
import java.time.Duration;
import org.springframework.stereotype.Service;

/**
 * 验证码生成、冷却和失败次数控制。
 */
@Service
public class VerificationCodeService {
    private static final Duration CODE_TTL = Duration.ofMinutes(10);
    private static final Duration COOLDOWN = Duration.ofSeconds(60);
    private static final int VERIFY_MAX_ATTEMPTS = 5;
    private final VerificationCodeStore store;
    private final UserAccountService users;
    private final EmailSender emailSender;
    private final SecureRandom random = new SecureRandom();

    public VerificationCodeService(VerificationCodeStore store, UserAccountService users, EmailSender emailSender) {
        this.store = store;
        this.users = users;
        this.emailSender = emailSender;
    }

    /**
     * 发送验证码；重发场景开启冷却校验，注册首次发送可关闭该校验。
     *
     * @param purpose 验证码用途
     * @param email 接收验证码的邮箱
     * @param enforceCooldown 是否拒绝仍处于冷却期的重发请求
     */
    public void send(CodePurpose purpose, String email, boolean enforceCooldown) {
        String normalized = users.normalizeEmail(email);
        if (enforceCooldown && store.isCoolingDown(purpose, normalized))
            throw new BizException(ErrorCode.RESEND_TOO_FREQUENT);
        String code = "%06d".formatted(random.nextInt(1_000_000));
        store.save(purpose, normalized, code, CODE_TTL);
        store.markCoolingDown(purpose, normalized, COOLDOWN);
        emailSender.sendVerificationCode(normalized, code);
    }

    public void verify(CodePurpose purpose, String email, String code) {
        String normalized = users.normalizeEmail(email);
        String saved = store.find(purpose, normalized);
        if (saved == null)
            throw new BizException(ErrorCode.VERIFICATION_CODE_INVALID);
        if (!saved.equals(code)) {
            if (store.incrementAttempts(purpose, normalized, CODE_TTL) >= VERIFY_MAX_ATTEMPTS)
                store.delete(purpose, normalized);
            throw new BizException(ErrorCode.VERIFICATION_CODE_INVALID);
        }
        store.delete(purpose, normalized);
    }
}
