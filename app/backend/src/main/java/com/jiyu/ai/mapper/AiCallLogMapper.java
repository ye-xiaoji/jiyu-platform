package com.jiyu.ai.mapper;

import com.jiyu.ai.entity.AiCallLogDO;
import com.jiyu.ai.projection.AiStatsRow;
import com.jiyu.ai.projection.AiErrorCountRow;
import com.jiyu.ai.projection.AiTrendRow;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * AI 调用日志数据访问接口；管理统计不接触 ai_message。
 */
@Mapper
public interface AiCallLogMapper extends BaseMapper<AiCallLogDO> {
    AiStatsRow selectStats();

    List<AiErrorCountRow> selectErrorCounts();

    List<AiTrendRow> selectTrend(@Param("from") java.time.Instant from);
}
