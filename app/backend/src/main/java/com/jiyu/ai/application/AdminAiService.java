package com.jiyu.ai.application;

import com.jiyu.ai.infrastructure.persistence.AiCallLogMapper;
import com.jiyu.ai.infrastructure.persistence.AiErrorCountRow;
import com.jiyu.ai.infrastructure.persistence.AiSessionMapper;
import com.jiyu.ai.infrastructure.persistence.AiStatsRow;
import com.jiyu.ai.infrastructure.persistence.AiTrendRow;
import com.jiyu.ai.web.AdminAiDtos;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** AI 管理统计用例；查询范围严格限制为调用日志和会话计数。 */
@Service
@RequiredArgsConstructor
public class AdminAiService {
  private final AiCallLogMapper callLogMapper;
  private final AiSessionMapper sessionMapper;

  @Transactional(readOnly = true)
  public AdminAiDtos.Stats stats() {
    AiStatsRow row = callLogMapper.selectStats();
    return new AdminAiDtos.Stats(
        row.getCallTotal(),
        sessionMapper.selectCount(null),
        row.getSuccessTotal(),
        row.getFailedTotal(),
        row.getAverageLatencyMs(),
        row.getPromptTokens(),
        row.getCompletionTokens(),
        row.getReasoningTokens(),
        callLogMapper.selectErrorCounts().stream().map(this::toErrorCount).toList(),
        callLogMapper.selectTrend(Instant.now().minus(6, ChronoUnit.DAYS)).stream()
            .map(this::toTrendPoint)
            .toList());
  }

  private AdminAiDtos.ErrorCount toErrorCount(AiErrorCountRow row) {
    return new AdminAiDtos.ErrorCount(row.getErrorCode(), row.getCount());
  }

  private AdminAiDtos.TrendPoint toTrendPoint(AiTrendRow row) {
    return new AdminAiDtos.TrendPoint(
        row.getDay(), row.getCalls(), row.getSuccesses(), row.getFailures());
  }
}
