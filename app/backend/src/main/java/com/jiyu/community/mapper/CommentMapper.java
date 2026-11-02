package com.jiyu.community.mapper;
import com.jiyu.community.entity.CommentDO;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jiyu.community.enums.CommentTargetType;
import com.jiyu.community.enums.ContentVisibilityStatus;
import com.jiyu.interaction.projection.MeCommentPageRow;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 统一评论数据访问接口。
 */
@Mapper
public interface CommentMapper extends BaseMapper<CommentDO> {
    IPage<MeCommentPageRow> selectMinePage(IPage<MeCommentPageRow> page, @Param("userId") Long userId,
            @Param("sort") String sort);

    /**
     * 内容物理删除时按目标清理评论，应用层事务保证无外键时的一致性。
     */
    @Delete("DELETE FROM comment WHERE target_type = #{targetType} AND target_id = #{targetId}")
    int deleteByTarget(@Param("targetType") CommentTargetType targetType, @Param("targetId") Long targetId);

    /**
     * 重复隐藏或恢复不更新版本和审计时间，保证状态操作本身幂等。
     */
    @org.apache.ibatis.annotations.Update("UPDATE comment SET visibility_status = #{status}, updated_at = CURRENT_TIMESTAMP, "
            + "version = version + 1 WHERE id = #{id} AND visibility_status <> #{status}")
    int updateVisibility(@Param("id") Long id, @Param("status") ContentVisibilityStatus status);
}
