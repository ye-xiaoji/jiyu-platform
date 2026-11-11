package com.jiyu.auth.store;

import com.jiyu.auth.enums.CodePurpose;
import java.time.Duration;

/**
 * 邮箱验证码存储抽象。
 */
public interface VerificationCodeStore {
    void save(CodePurpose purpose, String email, String code, Duration ttl);

    VerificationCodeCheck verifyAtomically(CodePurpose purpose, String email, String code, int maxAttempts,
            Duration codeTtl, Duration penaltyTtl);

    boolean isPenalized(CodePurpose purpose, String email);
}
