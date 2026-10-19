package com.jiyu.ai.infrastructure;

import com.jiyu.ai.application.AiProperties;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;

/**
 * AI 客户端装配；只配置 Spring AI 的 ChatClient 和读取超时。
 */
@Configuration
@EnableConfigurationProperties(AiProperties.class)
public class AiConfiguration {
    @Bean
    ChatClient aiChatClient(ChatModel chatModel) {
        return ChatClient.create(chatModel);
    }

    @Bean
    RestClientCustomizer aiRestClientTimeoutCustomizer(AiProperties properties) {
        return builder -> {
            HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
            JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
            requestFactory.setReadTimeout(properties.getReadTimeout());
            builder.requestFactory(requestFactory);
        };
    }
}
