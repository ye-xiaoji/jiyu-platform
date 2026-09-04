package com.jiyu;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** 集成测试基类。 */
@SpringBootTest
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {}
