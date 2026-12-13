package com.jiyu.ai.projection;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 管理统计聚合行。
 */
@Data
@NoArgsConstructor
public class AiStatsRow {
    private long callTotal;
    private long successTotal;
    private long failedTotal;
    private long averageLatencyMs;
    private long p95LatencyMs;
    private long promptTokens;
    private long completionTokens;
    private long reasoningTokens;
}
