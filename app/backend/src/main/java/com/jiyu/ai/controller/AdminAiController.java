package com.jiyu.ai.controller;

import com.jiyu.ai.dto.AdminAiDtos;

import com.jiyu.ai.service.AdminAiService;
import com.jiyu.common.web.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 管理统计接口；永远不返回聊天正文。
 */
@RestController
@RequestMapping("/api/admin/ai")
@RequiredArgsConstructor
public class AdminAiController {
    private final AdminAiService adminAiService;

    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AdminAiDtos.Stats> stats() {
        return ApiResponse.success(adminAiService.stats());
    }
}
