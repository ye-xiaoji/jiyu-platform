package com.jiyu;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class JiyuApplication {
  public static void main(String[] args) {
    SpringApplication.run(JiyuApplication.class, args);
  }
}
