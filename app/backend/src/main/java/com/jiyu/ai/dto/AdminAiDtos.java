package com.jiyu.ai.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * AI 管理端统计响应 DTO；不携带任何聊天正文。
 */
public final class AdminAiDtos {
    private AdminAiDtos() {
    }

    public record Stats(long callTotal, long sessionTotal, long successTotal, long failedTotal, long averageLatencyMs,
            long p95LatencyMs,
            long promptTokens, long completionTokens, long reasoningTokens, List<ErrorCount> errorCounts,
            List<TrendPoint> trend) {
    }

    public record ErrorCount(String errorCode, long count) {
    }

    public record TrendPoint(LocalDate day, long calls, long successes, long failures) {
    }
}
