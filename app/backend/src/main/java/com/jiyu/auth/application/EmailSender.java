package com.jiyu.auth.application;

/**
 * 邮件发送抽象，当前使用日志模拟。
 */
public interface EmailSender {
    void sendVerificationCode(String email, String code);
}
