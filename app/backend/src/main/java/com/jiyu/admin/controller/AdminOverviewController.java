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

    /**
     * 查询管理端概览。
     * <p>
     * 一次请求返回用户、商品、订单、购买意愿、社区内容与 AI 调用六组概况数字，避免前端并发拉取
     * 多个接口导致口径不一致。AI 部分只统计调用元数据，不包含任何聊天正文。
     *
     * @return 概览数据，各分组均为计数。
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AdminOverviewDtos.Overview> getOverview() {
        return ApiResponse.success(adminOverviewService.getOverview());
    }
}
