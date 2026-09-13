package com.jiyu.ai.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyu.ai.domain.AiCallStatus;
import com.jiyu.ai.domain.AiMessageRole;
import com.jiyu.ai.infrastructure.persistence.AiCallLogDO;
import com.jiyu.ai.infrastructure.persistence.AiCallLogMapper;
import com.jiyu.ai.infrastructure.persistence.AiMessageDO;
import com.jiyu.ai.infrastructure.persistence.AiMessageMapper;
import com.jiyu.ai.infrastructure.persistence.AiSessionDO;
import com.jiyu.ai.infrastructure.persistence.AiSessionMapper;
import com.jiyu.ai.infrastructure.redis.AiQuotaStore;
import com.jiyu.ai.web.AiDtos;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.common.web.PageQuery;
import com.jiyu.common.web.PageResult;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** AI 对话用例；先保存用户消息，模型成功后才保存助手消息。 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AiService {
  private static final String SYSTEM_PROMPT = "你是机域的技术助手。请使用清晰、准确的中文回答；不要生成 SQL，不要要求或复述个人隐私信息。";
  private static final Pattern HTTP_STATUS = Pattern.compile("\\b([45]\\d\\d)\\b");

  private final ChatClient chatClient;
  private final AiProperties properties;
  private final AiQuotaStore quotaStore;
  private final AiSessionMapper sessionMapper;
  private final AiMessageMapper messageMapper;
  private final AiCallLogMapper callLogMapper;

  @Value("${spring.ai.openai.api-key:not-configured}")
  private String configuredApiKey;

  @Transactional(readOnly = true)
  public AiDtos.StatusView status(Long userId) {
    long used = quotaStore.current(userId, today());
    long remaining = Math.max(0, properties.getDailyQuota() - used);
    return new AiDtos.StatusView(isConfigured(), used, remaining, properties.getDailyQuota());
  }

  @Transactional(noRollbackFor = BizException.class)
  public AiDtos.SessionDetail createSession(Long userId, AiDtos.CreateSessionRequest request) {
    String firstMessage = request == null ? null : blankToNull(request.message());
    AiSessionDO session = new AiSessionDO();
    session.setUserId(userId);
    session.setTitle(firstMessage == null ? "新会话" : titleOf(firstMessage));
    sessionMapper.insert(session);
    if (firstMessage != null) sendMessage(userId, session.getId(), firstMessage);
    return detail(userId, session.getId());
  }

  @Transactional(readOnly = true)
  public PageResult<AiDtos.SessionSummary> listSessions(Long userId, PageQuery query) {
    IPage<AiSessionDO> page =
        sessionMapper.selectPage(
            new Page<>(query.page(), query.size()),
            new LambdaQueryWrapper<AiSessionDO>()
                .eq(AiSessionDO::getUserId, userId)
                .orderByDesc(AiSessionDO::getUpdatedAt)
                .orderByDesc(AiSessionDO::getId));
    return new PageResult<>(
        page.getRecords().stream().map(this::toSummary).toList(),
        page.getCurrent(),
        page.getSize(),
        page.getTotal());
  }

  @Transactional(readOnly = true)
  public AiDtos.SessionDetail detail(Long userId, Long sessionId) {
    AiSessionDO session = requireOwnedSession(userId, sessionId);
    return new AiDtos.SessionDetail(
        session.getId(),
        session.getTitle(),
        session.getCreatedAt(),
        session.getUpdatedAt(),
        messageMapper.selectBySessionId(sessionId).stream().map(this::toMessage).toList());
  }

  @Transactional(noRollbackFor = BizException.class)
  public AiDtos.SendMessageView sendMessage(Long userId, Long sessionId, String content) {
    if (!isConfigured()) throw new BizException(ErrorCode.AI_NOT_CONFIGURED);
    AiSessionDO session = requireOwnedSession(userId, sessionId);
    if (content == null || content.isBlank()) throw new BizException(ErrorCode.VALIDATION_ERROR);
    if (content.length() > properties.getMessageMaxLength()) {
      throw new BizException(ErrorCode.AI_MESSAGE_TOO_LONG);
    }
    List<AiMessageDO> history = messageMapper.selectBySessionId(sessionId);
    if (history.size() >= properties.getSessionMessageMax()) {
      throw new BizException(ErrorCode.AI_SESSION_MESSAGE_LIMIT);
    }
    LocalDate today = today();
    long used = quotaStore.current(userId, today);
    if (used >= properties.getDailyQuota()) throw new BizException(ErrorCode.AI_QUOTA_EXCEEDED);
    quotaStore.increment(userId, today, quotaTtl());

    AiMessageDO userMessage = newMessage(sessionId, AiMessageRole.USER, content, 0, 0);
    messageMapper.insert(userMessage);
    if (history.isEmpty()) {
      sessionMapper.updateTitle(sessionId, titleOf(content));
      session.setTitle(titleOf(content));
    }

    long started = System.nanoTime();
    try {
      ChatResponse response = callModel(history, content);
      Generation generation = response == null ? null : response.getResult();
      String answer =
          generation == null || generation.getOutput() == null
              ? null
              : generation.getOutput().getText();
      String finishReason = generation == null ? null : generation.getMetadata().getFinishReason();
      Usage usage =
          response == null || response.getMetadata() == null
              ? null
              : response.getMetadata().getUsage();
      TokenUsage tokens = tokenUsage(usage);
      long latency = elapsedMillis(started);
      if ((answer == null || answer.isBlank()) && "length".equalsIgnoreCase(finishReason)) {
        recordCall(userId, sessionId, AiCallStatus.FAILED, "GENERATION_LENGTH", tokens, latency);
        throw new BizException(ErrorCode.AI_UNAVAILABLE, "模型未完成回答，请重试");
      }
      if (answer == null || answer.isBlank()) {
        recordCall(userId, sessionId, AiCallStatus.FAILED, "EMPTY_RESPONSE", tokens, latency);
        throw new BizException(ErrorCode.AI_UNAVAILABLE, "模型未返回有效回答，请重试");
      }
      AiMessageDO assistantMessage =
          newMessage(
              sessionId,
              AiMessageRole.ASSISTANT,
              answer,
              tokens.promptTokens(),
              tokens.completionTokens());
      messageMapper.insert(assistantMessage);
      sessionMapper.touch(sessionId);
      recordCall(userId, sessionId, AiCallStatus.SUCCESS, null, tokens, latency);
      return new AiDtos.SendMessageView(
          sessionId, toMessage(userMessage), toMessage(assistantMessage));
    } catch (BizException exception) {
      throw exception;
    } catch (Exception exception) {
      String errorCode = classifyFailure(exception);
      recordCall(
          userId,
          sessionId,
          AiCallStatus.FAILED,
          errorCode,
          TokenUsage.ZERO,
          elapsedMillis(started));
      throw new BizException(ErrorCode.AI_UNAVAILABLE);
    }
  }

  @Transactional
  public void deleteSession(Long userId, Long sessionId) {
    requireOwnedSession(userId, sessionId);
    sessionMapper.deleteById(sessionId);
  }

  private ChatResponse callModel(List<AiMessageDO> history, String content) {
    List<Message> messages = new ArrayList<>();
    for (AiMessageDO item : history) {
      messages.add(
          item.getRole() == AiMessageRole.USER
              ? new UserMessage(item.getContent())
              : new AssistantMessage(item.getContent()));
    }
    messages.add(new UserMessage(content));
    return chatClient.prompt().system(SYSTEM_PROMPT).messages(messages).call().chatResponse();
  }

  private boolean isConfigured() {
    String apiKey = configuredApiKey;
    return apiKey != null && !apiKey.isBlank() && !"not-configured".equals(apiKey);
  }

  private void recordCall(
      Long userId,
      Long sessionId,
      AiCallStatus status,
      String errorCode,
      TokenUsage tokens,
      long latency) {
    AiCallLogDO logEntry = new AiCallLogDO();
    logEntry.setUserId(userId);
    logEntry.setSessionId(sessionId);
    logEntry.setProvider(properties.getProvider());
    logEntry.setModel(properties.getModel());
    logEntry.setStatus(status);
    logEntry.setErrorCode(errorCode);
    logEntry.setPromptTokens(tokens.promptTokens());
    logEntry.setCompletionTokens(tokens.completionTokens());
    logEntry.setReasoningTokens(tokens.reasoningTokens());
    logEntry.setLatencyMs(latency);
    callLogMapper.insert(logEntry);
    if (errorCode == null) {
      log.info(
          "AI call provider={} model={} status={} promptTokens={} completionTokens={} reasoningTokens={} latencyMs={}",
          properties.getProvider(),
          properties.getModel(),
          status,
          tokens.promptTokens(),
          tokens.completionTokens(),
          tokens.reasoningTokens(),
          latency);
    } else {
      log.warn(
          "AI call provider={} model={} status={} errorCode={} promptTokens={} completionTokens={} reasoningTokens={} latencyMs={}",
          properties.getProvider(),
          properties.getModel(),
          status,
          errorCode,
          tokens.promptTokens(),
          tokens.completionTokens(),
          tokens.reasoningTokens(),
          latency);
    }
  }

  private TokenUsage tokenUsage(Usage usage) {
    if (usage == null) return TokenUsage.ZERO;
    int prompt = value(usage.getPromptTokens());
    int completion = value(usage.getCompletionTokens());
    int reasoning = 0;
    Object nativeUsage = usage.getNativeUsage();
    if (nativeUsage instanceof OpenAiApi.Usage openAiUsage
        && openAiUsage.completionTokenDetails() != null) {
      reasoning = value(openAiUsage.completionTokenDetails().reasoningTokens());
    }
    return new TokenUsage(prompt, completion, reasoning);
  }

  private String classifyFailure(Exception exception) {
    String name = exception.getClass().getSimpleName().toUpperCase();
    String message = exception.getMessage() == null ? "" : exception.getMessage();
    Matcher matcher = HTTP_STATUS.matcher(message);
    if (matcher.find()) {
      int status = Integer.parseInt(matcher.group(1));
      if (status == 429) return "HTTP_429";
      if (status >= 400 && status < 500) return "HTTP_4XX";
      if (status >= 500) return "HTTP_5XX";
    }
    if (name.contains("TIMEOUT") || message.toLowerCase().contains("timeout")) return "TIMEOUT";
    if (exception instanceof NonTransientAiException) return "HTTP_4XX";
    if (exception instanceof TransientAiException) return "NETWORK_ERROR";
    return "NETWORK_ERROR";
  }

  private AiSessionDO requireOwnedSession(Long userId, Long sessionId) {
    AiSessionDO session =
        sessionMapper.selectOne(
            new LambdaQueryWrapper<AiSessionDO>()
                .eq(AiSessionDO::getId, sessionId)
                .eq(AiSessionDO::getUserId, userId));
    if (session == null) throw new BizException(ErrorCode.AI_SESSION_NOT_FOUND);
    return session;
  }

  private AiMessageDO newMessage(
      Long sessionId, AiMessageRole role, String content, int promptTokens, int completionTokens) {
    AiMessageDO message = new AiMessageDO();
    message.setSessionId(sessionId);
    message.setRole(role);
    message.setContent(content);
    message.setPromptTokens(promptTokens);
    message.setCompletionTokens(completionTokens);
    return message;
  }

  private AiDtos.SessionSummary toSummary(AiSessionDO session) {
    return new AiDtos.SessionSummary(
        session.getId(), session.getTitle(), session.getCreatedAt(), session.getUpdatedAt());
  }

  private AiDtos.MessageView toMessage(AiMessageDO message) {
    return new AiDtos.MessageView(
        message.getId(),
        message.getRole(),
        message.getContent(),
        value(message.getPromptTokens()),
        value(message.getCompletionTokens()),
        message.getCreatedAt());
  }

  private String titleOf(String message) {
    return message.substring(0, Math.min(30, message.length()));
  }

  private String blankToNull(String value) {
    return value == null || value.isBlank() ? null : value.trim();
  }

  private LocalDate today() {
    return LocalDate.now();
  }

  private Duration quotaTtl() {
    Instant tomorrow = today().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant();
    return Duration.ofMillis(Math.max(1000, tomorrow.toEpochMilli() - System.currentTimeMillis()));
  }

  private long elapsedMillis(long started) {
    return Duration.ofNanos(System.nanoTime() - started).toMillis();
  }

  private int value(Integer value) {
    return value == null ? 0 : value;
  }

  private record TokenUsage(int promptTokens, int completionTokens, int reasoningTokens) {
    private static final TokenUsage ZERO = new TokenUsage(0, 0, 0);
  }
}
