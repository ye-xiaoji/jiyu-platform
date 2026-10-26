package com.jiyu.auth.application;

import com.jiyu.auth.domain.CodePurpose;
import java.time.Duration;

/**
 * 邮箱验证码存储抽象。
 */
public interface VerificationCodeStore {
    void save(CodePurpose purpose, String email, String code, Duration ttl);

    String find(CodePurpose purpose, String email);

    void delete(CodePurpose purpose, String email);

    int incrementAttempts(CodePurpose purpose, String email, Duration ttl);

    boolean isCoolingDown(CodePurpose purpose, String email);

    void markCoolingDown(CodePurpose purpose, String email, Duration ttl);

    VerificationCodeCheck verifyAtomically(CodePurpose purpose, String email, String code, int maxAttempts,
            Duration codeTtl, Duration penaltyTtl);

    boolean isPenalized(CodePurpose purpose, String email);
}
