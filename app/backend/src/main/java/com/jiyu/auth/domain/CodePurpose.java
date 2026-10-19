package com.jiyu.auth.domain;

/**
 * 验证码用途；用途参与存储键，避免不同流程互相消费验证码。
 */
public enum CodePurpose {
    REGISTER("register"),
    VERIFY_EMAIL("verify_email"),
    CHANGE_EMAIL("change_email"),
    RESET_PASSWORD("reset_password");

    private final String keySegment;

    CodePurpose(String keySegment) {
        this.keySegment = keySegment;
    }

    public String keySegment() {
        return keySegment;
    }
}
