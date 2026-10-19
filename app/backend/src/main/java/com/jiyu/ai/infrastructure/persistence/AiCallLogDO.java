package com.jiyu.ai.infrastructure.persistence;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyu.ai.domain.AiCallStatus;
import java.time.Instant;
import lombok.Data;

/**
 * AI 调用统计日志持久化对象；不包含任何聊天正文。
 */
@Data
@TableName("ai_call_log")
public class AiCallLogDO {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;
    private Long sessionId;
    private String provider;
    private String model;
    private AiCallStatus status;
    private String errorCode;
    private Integer promptTokens;
    private Integer completionTokens;
    private Integer reasoningTokens;
    private Long latencyMs;

    @TableField(fill = FieldFill.INSERT)
    private Instant createdAt;
}
