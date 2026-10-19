package com.jiyu.ai.infrastructure.persistence;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 失败码聚合行。
 */
@Data
@NoArgsConstructor
public class AiErrorCountRow {
    private String errorCode;
    private long count;
}
