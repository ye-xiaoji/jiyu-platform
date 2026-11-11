package com.jiyu.common.security;

import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;

/** 统一取得当前用户 ID；公开读取允许匿名，必需身份的调用沿用认证业务码。 */
public final class CurrentUser {
    private CurrentUser() {}

    public static Long optionalId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return Long.valueOf(authentication.getName());
    }

    public static Long requireId(Authentication authentication) {
        Long id = optionalId(authentication);
        if (id == null) {
            throw new BizException(ErrorCode.AUTH_REQUIRED);
        }
        return id;
    }
}
