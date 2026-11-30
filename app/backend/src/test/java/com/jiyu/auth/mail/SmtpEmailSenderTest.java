package com.jiyu.auth.mail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.jiyu.auth.config.AuthMailProperties;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.env.MockEnvironment;

/** 仅验证邮件构造与异常转换，不连接 SMTP。 */
class SmtpEmailSenderTest {
    private final JavaMailSender mailSender = mock(JavaMailSender.class);
    private final AuthMailProperties properties = new AuthMailProperties();
    private final MockEnvironment environment = new MockEnvironment()
            .withProperty("spring.mail.username", "sender@example.com");
    private final SmtpEmailSender sender = new SmtpEmailSender(mailSender, properties, environment);

    @Test
    void sendsCodeWithSubjectExpiryHintAndConfiguredFrom() {
        properties.setFrom("verification@example.com");
        sender.sendVerificationCode("recipient@example.com", "123456");
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        SimpleMailMessage message = captor.getValue();
        assertThat(message.getFrom()).isEqualTo("verification@example.com");
        assertThat(message.getTo()).containsExactly("recipient@example.com");
        assertThat(message.getSubject()).isEqualTo("机域验证码");
        assertThat(message.getText()).contains("123456", "有效期", "过期");
    }

    @Test
    void defaultsFromToSmtpUsernameWhenFromIsBlank() {
        properties.setFrom("  ");
        sender.sendVerificationCode("recipient@example.com", "123456");
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        assertThat(captor.getValue().getFrom()).isEqualTo("sender@example.com");
    }

    @Test
    void translatesMailFailureWithoutExposingProviderMessage() {
        doThrow(new MailSendException("敏感的邮件服务错误")).when(mailSender).send(any(SimpleMailMessage.class));
        assertThatThrownBy(() -> sender.sendVerificationCode("recipient@example.com", "123456"))
                .isInstanceOf(BizException.class)
                .hasMessage("验证码发送失败，请稍后重试")
                .extracting("errorCode").isEqualTo(ErrorCode.EMAIL_SEND_FAILED);
    }
}
