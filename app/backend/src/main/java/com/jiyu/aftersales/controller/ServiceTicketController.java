package com.jiyu.aftersales.controller;

import com.jiyu.aftersales.dto.ServiceTicketDtos;
import com.jiyu.aftersales.service.ServiceTicketService;
import com.jiyu.common.security.CurrentUser;
import com.jiyu.common.web.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 用户售后工单入口；只允许操作本人记录。 */
@RestController
@RequestMapping("/api/service-tickets")
@RequiredArgsConstructor
public class ServiceTicketController {
    private final ServiceTicketService ticketService;

    @PostMapping
    public ApiResponse<ServiceTicketDtos.TicketView> create(Authentication authentication,
            @Valid @RequestBody ServiceTicketDtos.CreateRequest request) {
        return ApiResponse.success(ticketService.create(CurrentUser.requireId(authentication), request));
    }

    @GetMapping
    public ApiResponse<List<ServiceTicketDtos.TicketView>> list(Authentication authentication) {
        return ApiResponse.success(ticketService.listMine(CurrentUser.requireId(authentication)));
    }

    @GetMapping("/{id}")
    public ApiResponse<ServiceTicketDtos.TicketView> detail(Authentication authentication, @PathVariable Long id) {
        return ApiResponse.success(ticketService.detailMine(CurrentUser.requireId(authentication), id));
    }
}
