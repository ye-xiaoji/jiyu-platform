package com.jiyu.ai;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.reactivestreams.Subscription;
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
import org.springframework.transaction.support.TransactionSynchronizationManager;
import reactor.core.publisher.Flux;
import reactor.core.publisher.SignalType;

/**
 * 测试用固定 ChatModel；通过特殊探针文本覆盖模型失败和 length 结束场景。
 */
@TestConfiguration(proxyBeanMethods = false)
public class AiTestConfiguration {
    @Bean
    @Primary
    ChatModel fakeChatModel() {
        return new FakeChatModel();
    }

    static final class FakeChatModel implements ChatModel {
        private final List<String> prompts = new CopyOnWriteArrayList<>();
        private final List<Boolean> synchronousCallTransactions = new CopyOnWriteArrayList<>();
        private volatile String answer = "这是测试环境的固定中文回答。";
        private volatile List<String> streamChunks = List.of("流式", "回答");
        private volatile int streamFailureAfter = -1;
        private volatile boolean streamMissingUsage;
        private volatile long streamDelayMs;
        private final AtomicBoolean streamCancelled = new AtomicBoolean();
        private final AtomicReference<Subscription> latestSubscription = new AtomicReference<>();

        void clearPrompts() {
            prompts.clear();
            synchronousCallTransactions.clear();
            answer = "这是测试环境的固定中文回答。";
            streamChunks = List.of("流式", "回答");
            streamFailureAfter = -1;
            streamMissingUsage = false;
            streamDelayMs = 0;
            streamCancelled.set(false);
            latestSubscription.set(null);
        }

        void setAnswer(String answer) {
            this.answer = answer;
        }

        void setStreamChunks(List<String> chunks) {
            this.streamChunks = List.copyOf(chunks);
        }

        void setStreamFailureAfter(int chunkCount) {
            this.streamFailureAfter = chunkCount;
        }

        void setStreamMissingUsage(boolean missing) {
            this.streamMissingUsage = missing;
        }

        void setStreamDelayMs(long delayMs) {
            this.streamDelayMs = delayMs;
        }

        boolean streamCancelled() {
            return streamCancelled.get();
        }

        void cancelLatestStream() {
            latestSubscription.getAndUpdate(subscription -> {
                if (subscription != null) {
                    subscription.cancel();
                    streamCancelled.set(true);
                }
                return subscription;
            });
        }

        String lastPrompt() {
            return prompts.get(prompts.size() - 1);
        }

        int promptCount() {
            return prompts.size();
        }

        List<Boolean> synchronousCallTransactions() {
            return List.copyOf(synchronousCallTransactions);
        }

        @Override
        public ChatResponse call(Prompt prompt) {
            synchronousCallTransactions.add(TransactionSynchronizationManager.isActualTransactionActive());
            String contents = prompt.getInstructions().stream().map(Message::getText).reduce("", (a, b) -> a + b);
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
            return response(content, finishReason, false);
        }

        private ChatResponse response(String content, String finishReason, boolean missingUsage) {
            Generation generation = new Generation(new AssistantMessage(content),
                    ChatGenerationMetadata.builder().finishReason(finishReason).build());
            ChatResponseMetadata.Builder metadata = ChatResponseMetadata.builder().model("mimo-v2.6-flash");
            if (!missingUsage) {
                metadata.usage(new Usage() {
                    public Integer getPromptTokens() {
                        return 12;
                    }

                    public Integer getCompletionTokens() {
                        return 8;
                    }

                    public Object getNativeUsage() {
                        return null;
                    }
                });
            }
            return new ChatResponse(List.of(generation), metadata.build());
        }

        @Override
        public ChatOptions getDefaultOptions() {
            return null;
        }

        @Override
        public Flux<ChatResponse> stream(Prompt prompt) {
            String contents = capture(prompt);
            if (contents.contains("__AI_FAILURE__")) {
                return Flux.error(new org.springframework.ai.retry.TransientAiException("test stream failure"));
            }
            if (contents.contains("__AI_LENGTH__"))
                return Flux.just(response("", "length", false));
            int count = streamFailureAfter < 0 ? streamChunks.size() : streamFailureAfter;
            Flux<ChatResponse> result = Flux.range(0, streamChunks.size()).take(count)
                    .map(index -> response(streamChunks.get(index), index == streamChunks.size() - 1 ? "stop" : null,
                            streamMissingUsage));
            if (streamFailureAfter >= 0) {
                result = Flux.concat(result,
                        Flux.error(new org.springframework.ai.retry.TransientAiException("mid-stream failure")));
            }
            if (streamDelayMs > 0)
                result = result.delayElements(Duration.ofMillis(streamDelayMs));
            return result.doOnSubscribe(latestSubscription::set).doFinally(signal -> {
                if (signal == SignalType.CANCEL)
                    streamCancelled.set(true);
            });
        }

        private String capture(Prompt prompt) {
            String contents = prompt.getInstructions().stream().map(Message::getText).reduce("", (a, b) -> a + b);
            prompts.add(contents);
            return contents;
        }
    }
}
