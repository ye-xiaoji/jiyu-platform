package com.jiyu.ai.controller;

import com.jiyu.ai.dto.AiDtos;

import com.jiyu.ai.service.AiService;
import com.jiyu.common.web.ApiResponse;
import com.jiyu.common.web.PageQuery;
import com.jiyu.common.web.PageResult;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 登录用户的 AI 会话接口。
 */
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {
    private final AiService aiService;

    @GetMapping("/status")
    public ApiResponse<AiDtos.StatusView> status(Authentication authentication) {
        return ApiResponse.success(aiService.status(userId(authentication)));
    }

    @PostMapping("/sessions")
    public ApiResponse<AiDtos.SessionDetail> create(Authentication authentication,
            @Valid @RequestBody(required = false) AiDtos.CreateSessionRequest request) {
        return ApiResponse.success(aiService.createSession(userId(authentication), request));
    }

    @GetMapping("/sessions")
    public ApiResponse<PageResult<AiDtos.SessionSummary>> list(Authentication authentication,
            @Valid @ModelAttribute PageQuery query) {
        return ApiResponse.success(aiService.listSessions(userId(authentication), query));
    }

    @GetMapping("/sessions/{id}")
    public ApiResponse<AiDtos.SessionDetail> detail(Authentication authentication, @PathVariable Long id) {
        return ApiResponse.success(aiService.detail(userId(authentication), id));
    }

    @PostMapping("/sessions/{id}/messages")
    public ApiResponse<AiDtos.SendMessageView> send(Authentication authentication, @PathVariable Long id,
            @Valid @RequestBody AiDtos.SendMessageRequest request) {
        return ApiResponse.success(aiService.sendMessage(userId(authentication), id, request.content()));
    }

    @PostMapping(value = "/sessions/{id}/messages/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(Authentication authentication, @PathVariable Long id,
            @Valid @RequestBody AiDtos.SendMessageRequest request) {
        return aiService.streamMessage(userId(authentication), id, request.content());
    }

    @DeleteMapping("/sessions/{id}")
    public ApiResponse<Void> delete(Authentication authentication, @PathVariable Long id) {
        aiService.deleteSession(userId(authentication), id);
        return ApiResponse.success(null);
    }

    private Long userId(Authentication authentication) {
        return Long.valueOf(authentication.getName());
    }
}
