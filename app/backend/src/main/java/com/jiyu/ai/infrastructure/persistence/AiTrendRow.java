package com.jiyu.ai.infrastructure.persistence;

import java.time.LocalDate;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 近七日趋势聚合行。
 */
@Data
@NoArgsConstructor
public class AiTrendRow {
    private LocalDate day;
    private long calls;
    private long successes;
    private long failures;
}
