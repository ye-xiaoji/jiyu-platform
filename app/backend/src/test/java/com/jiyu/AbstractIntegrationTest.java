package com.jiyu;

import com.jiyu.ai.AiTestConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/**
 * 集成测试基类。
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
@Import({AiTestConfiguration.class, TestStoreConfiguration.class})
public abstract class AbstractIntegrationTest {
}
