package com.jiyu.admin.controller;

import com.jiyu.admin.dto.AdminOverviewDtos;

import com.jiyu.admin.service.AdminOverviewService;
import com.jiyu.common.web.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端概览接口；一次响应返回所有概况数字。
 */
@RestController
@RequestMapping("/api/admin/overview")
@RequiredArgsConstructor
public class AdminOverviewController {
    private final AdminOverviewService adminOverviewService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AdminOverviewDtos.Overview> getOverview() {
        return ApiResponse.success(adminOverviewService.getOverview());
    }
}
