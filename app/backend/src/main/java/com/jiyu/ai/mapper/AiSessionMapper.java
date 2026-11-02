package com.jiyu.ai.mapper;

import com.jiyu.ai.entity.AiSessionDO;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Update;

/**
 * AI 会话数据访问接口。
 */
@Mapper
public interface AiSessionMapper extends BaseMapper<AiSessionDO> {
    @Update("UPDATE ai_session SET updated_at = CURRENT_TIMESTAMP WHERE id = #{id}")
    int touch(Long id);

    @Update("UPDATE ai_session SET title = #{title}, updated_at = CURRENT_TIMESTAMP WHERE id = #{id}")
    int updateTitle(@org.apache.ibatis.annotations.Param("id") Long id,
            @org.apache.ibatis.annotations.Param("title") String title);
}
