package com.jiyu.auth.infrastructure.storage;

import static org.assertj.core.api.Assertions.assertThat;

import com.jiyu.auth.domain.CodePurpose;
import org.junit.jupiter.api.Test;

class AuthRedisKeysTest {
    @Test
    void keysUseStableLowercaseSegmentsAndNeverExposeEmailOrToken() {
        String email = " User@example.com ";
        String token = "refresh-token-with-sensitive-value";

        assertThat(AuthRedisKeys.code(CodePurpose.VERIFY_EMAIL, email))
                .matches("jiyu:auth:code:verify_email:[0-9a-f]{64}").doesNotContainIgnoringCase("user@example.com");
        assertThat(AuthRedisKeys.attempts(CodePurpose.RESET_PASSWORD, email))
                .matches("jiyu:auth:attempts:reset_password:[0-9a-f]{64}");
        assertThat(AuthRedisKeys.cooldown(CodePurpose.CHANGE_EMAIL, email))
                .matches("jiyu:auth:cooldown:change_email:[0-9a-f]{64}");
        assertThat(AuthRedisKeys.refreshToken(token)).matches("jiyu:auth:refresh:token:[0-9a-f]{64}")
                .doesNotContain(token);
        assertThat(AuthRedisKeys.refreshUser(42L)).isEqualTo("jiyu:auth:refresh:user:42");
    }
}
