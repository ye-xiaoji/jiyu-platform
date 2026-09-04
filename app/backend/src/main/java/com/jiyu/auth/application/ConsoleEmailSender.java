package com.jiyu.auth.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** 开发环境模拟邮件发送器。 */
@Component
public class ConsoleEmailSender implements EmailSender {
  private static final Logger log = LoggerFactory.getLogger(ConsoleEmailSender.class);

  public void sendVerificationCode(String email, String code) {
    log.info("【机域】验证码 email={} code={}", email, code);
  }
}
