package com.jiyu.auth.application;

/**
 * 原子验证码消费结果。
 */
public enum VerificationCodeCheck {
    SUCCESS,
    INVALID,
    TOO_MANY_ATTEMPTS,
    PENALIZED
}
