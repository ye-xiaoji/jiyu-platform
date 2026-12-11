package com.jiyu.ai.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.fasterxml.jackson.databind.JsonNode;
import com.jiyu.ai.enums.AiMessageRole;
import java.time.Instant;
import lombok.Data;

/**
 * AI 消息持久化对象；不包含 reasoning_content。
 */
@Data
@TableName(value = "ai_message", autoResultMap = true)
public class AiMessageDO {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long sessionId;
    private AiMessageRole role;
    private String content;
    private Integer promptTokens;
    private Integer completionTokens;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private JsonNode sources;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private JsonNode proposedAction;

    private Boolean incomplete;

    /** 生成该助手回答时使用的提示词版本；用户消息为空。 */
    private String promptVersion;

    @TableField(fill = FieldFill.INSERT)
    private Instant createdAt;
}
