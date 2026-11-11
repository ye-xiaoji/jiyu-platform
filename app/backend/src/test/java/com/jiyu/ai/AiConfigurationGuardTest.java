package com.jiyu.ai;

import com.jiyu.TestStoreConfiguration;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.jiyu.ai.service.AiService;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * 未配置密钥时的 AI 守卫测试；启动上下文仍必须成功。
 */
@SpringBootTest(properties = "spring.ai.openai.api-key=not-configured")
@ActiveProfiles("test")
@Import({AiTestConfiguration.class, TestStoreConfiguration.class})
class AiConfigurationGuardTest {
    @Autowired
    private AiService aiService;

    @Test
    void unconfiguredModelIsReportedBeforeSessionLookup() {
        assertThatThrownBy(() -> aiService.sendMessage(1L, 1L, "测试")).isInstanceOf(BizException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.AI_NOT_CONFIGURED);
    }
}
