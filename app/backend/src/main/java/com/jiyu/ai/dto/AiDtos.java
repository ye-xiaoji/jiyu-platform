package com.jiyu.ai.dto;

import com.jiyu.ai.enums.AiMessageRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

/**
 * AI 用户端接口请求与响应 DTO。
 */
public final class AiDtos {
    private AiDtos() {
    }

    public record StatusView(boolean configured, long dailyUsed, long dailyRemaining, long dailyLimit) {
    }

    public record CreateSessionRequest(@Size(max = 2000) String message,
            @jakarta.validation.constraints.Positive Long productId) {
    }

    public record SendMessageRequest(@NotBlank @Size(max = 2000) String content) {
    }

    public record SessionSummary(Long id, String title, Instant createdAt, Instant updatedAt) {
    }

    public record MessageView(Long id, AiMessageRole role, String content, int promptTokens, int completionTokens,
            Instant createdAt, List<SourceView> sources, boolean incomplete) {
    }

    public record SourceView(String type, Long id, String title) {
    }

    public record SessionDetail(Long id, String title, Instant createdAt, Instant updatedAt, Long contextProductId,
            List<MessageView> messages) {
    }

    public record SendMessageView(Long sessionId, MessageView userMessage, MessageView assistantMessage) {
    }

    public record StreamDelta(String text) {
    }

    /** model 与 promptVersion 为可选扩展字段，前端可忽略；用于对账实际使用的模型与提示词版本。 */
    public record StreamDone(Long messageId, List<SourceView> sources, int promptTokens, int completionTokens,
            String model, String promptVersion) {
    }

    public record StreamError(String code, String message) {
    }
}
