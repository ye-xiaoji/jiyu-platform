package com.jiyu.auth.mail;

import static org.assertj.core.api.Assertions.assertThat;

import com.jiyu.auth.config.AuthPropertiesConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.mail.MailSenderAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/** 条件装配与启动配置校验，测试不执行网络发送。 */
class EmailSenderConfigurationTest {
    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(MailSenderAutoConfiguration.class))
            .withUserConfiguration(AuthPropertiesConfiguration.class, ConsoleEmailSender.class, SmtpEmailSender.class);

    @Test
    void testAndDevUseConsoleByDefault() {
        for (String profile : new String[] { "test", "dev" }) {
            runner.withPropertyValues("spring.profiles.active=" + profile).run(context -> {
                assertThat(context).hasSingleBean(EmailSender.class).hasSingleBean(ConsoleEmailSender.class)
                        .doesNotHaveBean(SmtpEmailSender.class);
            });
        }
    }

    @Test
    void explicitlyDisabledUsesConsoleEvenWithMailConfiguration() {
        configuredRunner().withPropertyValues("jiyu.auth.mail.enabled=false").run(context -> {
            assertThat(context).hasSingleBean(EmailSender.class).hasSingleBean(ConsoleEmailSender.class)
                    .doesNotHaveBean(SmtpEmailSender.class);
        });
    }

    @Test
    void enabledUsesOnlySmtp() {
        configuredRunner().withPropertyValues("jiyu.auth.mail.enabled=true").run(context -> {
            assertThat(context).hasSingleBean(EmailSender.class).hasSingleBean(SmtpEmailSender.class)
                    .doesNotHaveBean(ConsoleEmailSender.class);
        });
    }

    @Test
    void enabledFailsForEachMissingRequiredSetting() {
        for (String missing : new String[] { "host", "username", "password" }) {
            configuredRunner().withPropertyValues("jiyu.auth.mail.enabled=true", "spring.mail." + missing + "=")
                    .run(context -> assertThat(context).hasFailed());
        }
    }

    private ApplicationContextRunner configuredRunner() {
        return runner.withPropertyValues("spring.mail.host=smtp.example.com",
                "spring.mail.username=sender@example.com", "spring.mail.password=test-placeholder");
    }
}
