package com.jiyu.ai.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyu.ai.enums.AiCallStatus;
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
    /** 实际引擎：java 为进程内 Spring AI，python 为外部 AI 服务。 */
    private String engine;
    /** 贯穿 Java、Python 与模型的追踪 ID；进程内引擎为空。 */
    private String traceId;
    private AiCallStatus status;
    private String errorCode;
    private Integer promptTokens;
    private Integer completionTokens;
    private Integer reasoningTokens;
    private Long latencyMs;

    @TableField(fill = FieldFill.INSERT)
    private Instant createdAt;
}
