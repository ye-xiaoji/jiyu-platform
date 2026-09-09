package com.jiyu.community.infrastructure.persistence;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jiyu.community.domain.CommentTargetType;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 统一评论数据访问接口。 */
@Mapper
public interface CommentMapper extends BaseMapper<CommentDO> {
  /** 内容物理删除时按目标清理评论，应用层事务保证无外键时的一致性。 */
  @Delete("DELETE FROM comment WHERE target_type = #{targetType} AND target_id = #{targetId}")
  int deleteByTarget(
      @Param("targetType") CommentTargetType targetType, @Param("targetId") Long targetId);
}
