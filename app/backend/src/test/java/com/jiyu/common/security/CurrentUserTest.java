package com.jiyu.common.security;

import static org.junit.jupiter.api.Assertions.*;

import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

class CurrentUserTest {
    @Test
    void anonymousAndUnauthenticatedHaveNoUserId() {
        var anonymous = new AnonymousAuthenticationToken("test", "anonymousUser",
                List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS")));
        var unauthenticated = new UsernamePasswordAuthenticationToken("42", "unused");
        assertNull(CurrentUser.optionalId(null));
        assertNull(CurrentUser.optionalId(anonymous));
        assertNull(CurrentUser.optionalId(unauthenticated));
        assertEquals(ErrorCode.AUTH_REQUIRED, assertThrows(BizException.class,
                () -> CurrentUser.requireId(null)).getErrorCode());
        assertEquals(ErrorCode.AUTH_REQUIRED, assertThrows(BizException.class,
                () -> CurrentUser.requireId(unauthenticated)).getErrorCode());
        assertEquals(ErrorCode.AUTH_REQUIRED, assertThrows(BizException.class,
                () -> CurrentUser.requireId(anonymous)).getErrorCode());
    }

    @Test
    void authenticatedUserIdIsParsedWithoutChangingInvalidNameBehavior() {
        var authenticated = new UsernamePasswordAuthenticationToken("42", null, List.of());
        assertEquals(42L, CurrentUser.optionalId(authenticated));
        assertEquals(42L, CurrentUser.requireId(authenticated));
        assertThrows(NumberFormatException.class, () -> CurrentUser.requireId(
                new UsernamePasswordAuthenticationToken("invalid", null, List.of())));
    }
}
