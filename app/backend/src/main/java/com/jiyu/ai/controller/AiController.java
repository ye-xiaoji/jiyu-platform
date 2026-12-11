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
import com.jiyu.common.security.CurrentUser;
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

    /**
     * 查询 AI 助手可用状态与今日额度。
     * <p>
     * configured 表示服务端模型密钥是否齐全，为 false 时本接口仍可用，但发消息会返回
     * AI_NOT_CONFIGURED。额度按用户按天在 Redis 计数，跨天自动释放。
     *
     * @param authentication 当前登录身份。
     * @return 是否已配置，以及今日已用、剩余与上限次数。
     */
    @GetMapping("/status")
    public ApiResponse<AiDtos.StatusView> status(Authentication authentication) {
        return ApiResponse.success(aiService.status(CurrentUser.requireId(authentication)));
    }

    /**
     * 新建 AI 会话，可选带首条消息与主题商品。
     * <p>
     * 会话先独立提交，首条消息的模型调用不占用数据库事务，模型失败时可以重试而不会留下半成品
     * 会话；标题取首条消息截断。指定 productId 时商品必须存在，否则返回 PRODUCT_NOT_FOUND。
     *
     * @param authentication 当前登录身份。
     * @param request        可选请求体：首条消息（≤2000 字符）与主题商品 ID。
     * @return 新会话详情，含首轮问答。
     */
    @PostMapping("/sessions")
    public ApiResponse<AiDtos.SessionDetail> create(Authentication authentication,
            @Valid @RequestBody(required = false) AiDtos.CreateSessionRequest request) {
        return ApiResponse.success(aiService.createSession(CurrentUser.requireId(authentication), request));
    }

    /**
     * 分页读取当前用户的 AI 会话。
     * <p>
     * 只返回本人会话，按最近更新时间倒序。
     *
     * @param authentication 当前登录身份。
     * @param query          分页参数。
     * @return 会话摘要分页。
     */
    @GetMapping("/sessions")
    public ApiResponse<PageResult<AiDtos.SessionSummary>> list(Authentication authentication,
            @Valid @ModelAttribute PageQuery query) {
        return ApiResponse.success(aiService.listSessions(CurrentUser.requireId(authentication), query));
    }

    /**
     * 读取会话详情与全部消息。
     * <p>
     * 会话不存在或不属于当前用户统一返回 AI_SESSION_NOT_FOUND，不区分两种情况；消息附带引用来源
     * 与 incomplete 标记（上游中断时为 true）。
     *
     * @param authentication 当前登录身份。
     * @param id             会话 ID。
     * @return 会话详情与按时间正序的消息列表。
     */
    @GetMapping("/sessions/{id}")
    public ApiResponse<AiDtos.SessionDetail> detail(Authentication authentication, @PathVariable Long id) {
        return ApiResponse.success(aiService.detail(CurrentUser.requireId(authentication), id));
    }

    /**
     * 同步发送一条消息并等待完整回答。
     * <p>
     * 依次校验：模型已配置（AI_NOT_CONFIGURED）、会话归属（AI_SESSION_NOT_FOUND）、内容非空、
     * 长度不超上限（AI_MESSAGE_TOO_LONG）、会话消息数未达上限（AI_SESSION_MESSAGE_LIMIT）、
     * 今日额度未用完（AI_QUOTA_EXCEEDED）。额度在真正调用模型前扣减，调用失败或中断同样计一次。
     *
     * @param authentication 当前登录身份。
     * @param id             会话 ID。
     * @param request        消息内容（≤2000 字符）。
     * @return 用户消息与助手回复，含引用来源与 token 统计。
     */
    @PostMapping("/sessions/{id}/messages")
    public ApiResponse<AiDtos.SendMessageView> send(Authentication authentication, @PathVariable Long id,
            @Valid @RequestBody AiDtos.SendMessageRequest request) {
        return ApiResponse.success(aiService.sendMessage(CurrentUser.requireId(authentication), id, request.content()));
    }

    /**
     * 流式发送消息（SSE）。
     * <p>
     * 事件类型：delta 为增量文本，done 为结束（带消息 ID、引用与 token 统计），error 为失败
     * （带业务码）。校验类失败也以 error 事件返回且 HTTP 状态仍为 200，保证前端能读取事件流；
     * 客户端断开时会取消上游模型调用，但额度已在调用前扣减，不会退还。
     *
     * @param authentication 当前登录身份。
     * @param id             会话 ID。
     * @param request        消息内容（≤2000 字符）。
     * @return SSE 事件流。
     */
    @PostMapping(value = "/sessions/{id}/messages/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(Authentication authentication, @PathVariable Long id,
            @Valid @RequestBody AiDtos.SendMessageRequest request) {
        return aiService.streamMessage(CurrentUser.requireId(authentication), id, request.content());
    }

    /**
     * 删除当前用户的会话。
     * <p>
     * 会话不存在或非本人返回 AI_SESSION_NOT_FOUND。会话内消息随会话级联删除；调用日志的
     * session_id 置空而非删除，因此管理端历史统计不会因删会话而缩水。
     *
     * @param authentication 当前登录身份。
     * @param id             会话 ID。
     * @return 统一响应信封，成功时 data 为 null。
     */
    @DeleteMapping("/sessions/{id}")
    public ApiResponse<Void> delete(Authentication authentication, @PathVariable Long id) {
        aiService.deleteSession(CurrentUser.requireId(authentication), id);
        return ApiResponse.success(null);
    }

}
