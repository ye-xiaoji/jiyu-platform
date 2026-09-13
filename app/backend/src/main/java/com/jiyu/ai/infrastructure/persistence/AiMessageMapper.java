package com.jiyu.ai.infrastructure.persistence;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/** AI 消息数据访问接口。 */
@Mapper
public interface AiMessageMapper extends BaseMapper<AiMessageDO> {
  @Select(
      "SELECT id, session_id, role, content, prompt_tokens, completion_tokens, created_at "
          + "FROM ai_message WHERE session_id = #{sessionId} ORDER BY created_at ASC, id ASC")
  List<AiMessageDO> selectBySessionId(Long sessionId);
}
