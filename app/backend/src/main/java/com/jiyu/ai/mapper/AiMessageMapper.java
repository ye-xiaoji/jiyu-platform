package com.jiyu.ai.mapper;

import com.jiyu.ai.entity.AiMessageDO;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;

/**
 * AI 消息数据访问接口。
 */
@Mapper
public interface AiMessageMapper extends BaseMapper<AiMessageDO> {
    /**
     * PostgreSQL 不会把 JacksonTypeHandler 的字符串参数隐式转换为 JSONB，显式转换保证来源落库。
     */
    @Insert("INSERT INTO ai_message (session_id, role, content, prompt_tokens, completion_tokens, sources, incomplete, "
            + "prompt_version, proposed_action, created_at) "
            + "VALUES (#{sessionId}, #{role}, #{content}, #{promptTokens}, #{completionTokens}, "
            + "CAST(#{sources, typeHandler=com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler} AS jsonb), "
            + "COALESCE(#{incomplete}, FALSE), #{promptVersion}, "
            + "CAST(#{proposedAction, typeHandler=com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler} AS jsonb), CURRENT_TIMESTAMP)")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertMessage(AiMessageDO message);

    List<AiMessageDO> selectBySessionId(@Param("sessionId") Long sessionId);
}
