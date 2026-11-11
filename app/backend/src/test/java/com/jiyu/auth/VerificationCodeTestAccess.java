package com.jiyu.auth;

import com.jiyu.auth.store.InMemoryVerificationCodeStore;
import com.jiyu.auth.enums.CodePurpose;
import java.time.Instant;
import java.util.Map;
import org.springframework.test.util.ReflectionTestUtils;

/** 测试读取内存验证码，不向生产接口暴露查询能力。 */
public final class VerificationCodeTestAccess {
    private VerificationCodeTestAccess() {}
    public static String find(InMemoryVerificationCodeStore store, CodePurpose purpose, String email) {
        Map<?, ?> codes = (Map<?, ?>) ReflectionTestUtils.getField(store, "codes");
        Object entry = codes.get(purpose.name() + ":" + email);
        if (entry == null)
            return null;
        Instant expiresAt = ReflectionTestUtils.invokeMethod(entry, "expiresAt");
        return expiresAt.isBefore(Instant.now()) ? null : ReflectionTestUtils.invokeMethod(entry, "code");
    }
}
