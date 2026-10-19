package com.jiyu.order.application;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

/**
 * 生成可读订单号；唯一性由数据库约束最终兜底。
 */
@Component
public class OrderNoGenerator {
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final char[] ALPHANUMERIC = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ".toCharArray();

    private final SecureRandom random = new SecureRandom();

    public String next() {
        StringBuilder suffix = new StringBuilder(8);
        for (int index = 0; index < 8; index++) {
            suffix.append(ALPHANUMERIC[random.nextInt(ALPHANUMERIC.length)]);
        }
        return LocalDateTime.now().format(TIMESTAMP) + suffix;
    }
}
