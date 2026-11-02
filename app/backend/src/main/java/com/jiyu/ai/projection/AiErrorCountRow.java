package com.jiyu.ai.projection;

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
