package com.jiyu.auth.application;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 开发环境模拟邮件发送器。
 */
@Component
@Slf4j
public class ConsoleEmailSender implements EmailSender {
    public void sendVerificationCode(String email, String code) {
        log.info("【机域】验证码 email={} code={}", email, code);
    }
}
