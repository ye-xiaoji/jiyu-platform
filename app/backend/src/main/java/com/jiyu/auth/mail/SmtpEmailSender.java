package com.jiyu.auth.mail;

import com.jiyu.auth.config.AuthMailProperties;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/** SMTP 验证码发送通道；启用后配置缺失必须拒绝启动，不能回退到控制台。 */
@Component
@ConditionalOnProperty(prefix = "jiyu.auth.mail", name = "enabled", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class SmtpEmailSender implements EmailSender {
    private final JavaMailSender mailSender;
    private final AuthMailProperties properties;
    private final Environment environment;

    @PostConstruct
    void validateConfiguration() {
        for (String key : new String[] { "spring.mail.host", "spring.mail.username", "spring.mail.password" }) {
            if (!StringUtils.hasText(environment.getProperty(key))) {
                throw new IllegalStateException("启用 SMTP 时必须配置 " + key);
            }
        }
    }

    @Override
    public void sendVerificationCode(String email, String code) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(StringUtils.hasText(properties.getFrom())
                ? properties.getFrom() : environment.getRequiredProperty("spring.mail.username"));
        message.setTo(email);
        message.setSubject("机域验证码");
        message.setText("您的机域验证码为：" + code + "。请在有效期内使用，过期后需重新获取。请勿向他人透露验证码。");
        try {
            mailSender.send(message);
        } catch (MailException exception) {
            // SMTP 异常消息可能包含收件人或邮件正文，只记录异常类型。
            log.warn("验证码邮件发送失败，异常类型={}", exception.getClass().getSimpleName());
            throw new BizException(ErrorCode.EMAIL_SEND_FAILED, "验证码发送失败，请稍后重试");
        }
    }
}
