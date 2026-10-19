package com.jiyu;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 机域后端启动入口：模块化单体，所有业务域共享一个进程与一个数据库。
 *
 * <p>{@code @EnableScheduling} 支撑订单超时自动取消等定时任务；任务内部使用条件状态迁移，多实例部署时也不会重复回补库存。
 *
 * <p>必须在 {@code app/backend} 目录下启动：媒体存储默认路径 {@code var/media} 是相对工作目录解析的，换个目录会把文件写到错误位置。
 */
@SpringBootApplication
@EnableScheduling
public class JiyuApplication {
    public static void main(String[] args) {
        SpringApplication.run(JiyuApplication.class, args);
    }
}
