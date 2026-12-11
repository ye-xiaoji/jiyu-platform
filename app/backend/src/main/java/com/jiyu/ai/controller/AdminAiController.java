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

    /**
     * 查询 AI 调用统计。
     * <p>
     * 只返回聚合数据：调用数、会话数、成功与失败数、平均耗时、token 用量、错误码分布与按天趋势。
     * 数据全部来自不含正文的调用日志表，管理端查询不 JOIN 消息表，因此管理员无法看到聊天内容。
     *
     * @return AI 调用统计。
     */
    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AdminAiDtos.Stats> stats() {
        return ApiResponse.success(adminAiService.stats());
    }
}
