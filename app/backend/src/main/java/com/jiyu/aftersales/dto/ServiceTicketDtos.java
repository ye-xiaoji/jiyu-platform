package com.jiyu.aftersales.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.jiyu.aftersales.enums.ServiceTicketStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** 售后工单请求与响应；不返回用户邮箱、聊天正文或内部处理信息。 */
public final class ServiceTicketDtos {
    private ServiceTicketDtos() {
    }

    public record CreateRequest(@NotNull @Positive Long productId,
            @Size(max = 500) String symptom,
            @Size(max = 32) String errorCode,
            @NotBlank @Size(max = 4000) String summary,
            JsonNode sources) {
    }

    public record TicketView(Long id, Long userId, Long productId, String productTitle, String symptom, String errorCode,
            String summary, JsonNode sources, ServiceTicketStatus status, String adminNote,
            Instant createdAt, Instant updatedAt) {
    }

    public record AdminUpdateRequest(@NotNull ServiceTicketStatus status, @Size(max = 2000) String adminNote) {
    }
}
