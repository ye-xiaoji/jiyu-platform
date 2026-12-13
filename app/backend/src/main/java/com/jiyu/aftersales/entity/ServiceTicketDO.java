package com.jiyu.aftersales.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.fasterxml.jackson.databind.JsonNode;
import com.jiyu.aftersales.enums.ServiceTicketStatus;
import java.time.Instant;
import lombok.Data;

/** 售后工单；引用保存为 JSONB，避免把聊天正文复制进工单。 */
@Data
@TableName(value = "service_ticket", autoResultMap = true)
public class ServiceTicketDO {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;
    private Long productId;
    private String productTitle;
    private String symptom;
    private String errorCode;
    private String summary;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private JsonNode sources;

    private ServiceTicketStatus status;
    private String adminNote;

    @TableField(fill = FieldFill.INSERT)
    private Instant createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Instant updatedAt;
}
