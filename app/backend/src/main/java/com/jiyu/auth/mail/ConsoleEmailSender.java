package com.jiyu.auth.mail;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 开发环境模拟邮件发送器。
 */
@Component
@ConditionalOnProperty(prefix = "jiyu.auth.mail", name = "enabled", havingValue = "false", matchIfMissing = true)
@Slf4j
public class ConsoleEmailSender implements EmailSender {
    public void sendVerificationCode(String email, String code) {
        log.info("【机域】验证码 email={} code={}", email, code);
    }
}
