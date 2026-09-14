package com.jiyu.ai;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.metadata.ChatGenerationMetadata;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import reactor.core.publisher.Flux;

/** 测试用固定 ChatModel；通过特殊探针文本覆盖模型失败和 length 结束场景。 */
@TestConfiguration(proxyBeanMethods = false)
public class AiTestConfiguration {
  @Bean
  @Primary
  ChatModel fakeChatModel() {
    return new FakeChatModel();
  }

  static final class FakeChatModel implements ChatModel {
    private final List<String> prompts = new CopyOnWriteArrayList<>();
    private volatile String answer = "这是测试环境的固定中文回答。";

    void clearPrompts() {
      prompts.clear();
      answer = "这是测试环境的固定中文回答。";
    }

    void setAnswer(String answer) {
      this.answer = answer;
    }

    String lastPrompt() {
      return prompts.get(prompts.size() - 1);
    }

    @Override
    public ChatResponse call(Prompt prompt) {
      String contents =
          prompt.getInstructions().stream().map(Message::getText).reduce("", (a, b) -> a + b);
      prompts.add(contents);
      if (contents.contains("__AI_FAILURE__")) {
        throw new org.springframework.ai.retry.TransientAiException("test network failure");
      }
      if (contents.contains("__AI_LENGTH__")) {
        return response("", "length");
      }
      return response(answer, "stop");
    }

    private ChatResponse response(String content, String finishReason) {
      Generation generation =
          new Generation(
              new AssistantMessage(content),
              ChatGenerationMetadata.builder().finishReason(finishReason).build());
      return new ChatResponse(
          List.of(generation),
          ChatResponseMetadata.builder()
              .model("mimo-v2.5")
              .usage(
                  new Usage() {
                    public Integer getPromptTokens() {
                      return 12;
                    }

                    public Integer getCompletionTokens() {
                      return 8;
                    }

                    public Object getNativeUsage() {
                      return null;
                    }
                  })
              .build());
    }

    @Override
    public ChatOptions getDefaultOptions() {
      return null;
    }

    @Override
    public Flux<ChatResponse> stream(Prompt prompt) {
      return Flux.just(call(prompt));
    }
  }
}
