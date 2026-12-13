package com.jiyu.aftersales.controller;

import com.jiyu.aftersales.dto.ServiceTicketDtos;
import com.jiyu.aftersales.enums.ServiceTicketStatus;
import com.jiyu.aftersales.service.ServiceTicketService;
import com.jiyu.common.web.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 管理端售后工单列表与状态流转；鉴权由全局 /api/admin/** 规则负责。 */
@RestController
@RequestMapping("/api/admin/service-tickets")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminServiceTicketController {
    private final ServiceTicketService ticketService;

    @GetMapping
    public ApiResponse<List<ServiceTicketDtos.TicketView>> list(
            @RequestParam(required = false) ServiceTicketStatus status) {
        return ApiResponse.success(ticketService.listAdmin(status));
    }

    @PatchMapping("/{id}")
    public ApiResponse<ServiceTicketDtos.TicketView> update(@PathVariable Long id,
            @Valid @RequestBody ServiceTicketDtos.AdminUpdateRequest request) {
        return ApiResponse.success(ticketService.updateAdmin(id, request));
    }
}
