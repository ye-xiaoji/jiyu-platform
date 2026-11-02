package com.jiyu.interaction.mapper;
import com.jiyu.interaction.entity.ContentLikeDO;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jiyu.interaction.enums.LikeTargetType;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 内容点赞关系数据访问接口。
 */
@Mapper
public interface ContentLikeMapper extends BaseMapper<ContentLikeDO> {
    /**
     * 同一用户/目标的 toggle 在事务内串行；哈希碰撞只会增加等待，不会混用关系。
     */
    @Select("SELECT 1 FROM pg_advisory_xact_lock(hashtextextended("
            + "CONCAT('like:', #{userId}, ':', #{targetType}, ':', #{targetId}), 0))")
    int lockToggle(@Param("userId") Long userId, @Param("targetType") LikeTargetType targetType,
            @Param("targetId") Long targetId);

    /**
     * 唯一约束把并发重复点赞收敛为一次插入，返回 0 表示关系已存在。
     */
    @Insert("INSERT INTO content_like (user_id, target_type, target_id, version, created_at, updated_at) "
            + "VALUES (#{userId}, #{targetType}, #{targetId}, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) "
            + "ON CONFLICT (user_id, target_type, target_id) DO NOTHING")
    int insertIgnore(@Param("userId") Long userId, @Param("targetType") LikeTargetType targetType,
            @Param("targetId") Long targetId);

    @Delete("DELETE FROM content_like WHERE user_id = #{userId} AND target_type = #{targetType} "
            + "AND target_id = #{targetId}")
    int deleteByUserTarget(@Param("userId") Long userId, @Param("targetType") LikeTargetType targetType,
            @Param("targetId") Long targetId);

    @Delete("DELETE FROM content_like WHERE target_type = #{targetType} AND target_id = #{targetId}")
    int deleteByTarget(@Param("targetType") LikeTargetType targetType, @Param("targetId") Long targetId);

    @Delete("DELETE FROM content_like WHERE target_type = #{targetType} AND target_id = #{targetId}")
    int deleteByTargetRaw(@Param("targetType") String targetType, @Param("targetId") Long targetId);

    @Select("SELECT COUNT(*) FROM content_like l "
            + "LEFT JOIN post p ON l.target_type = 'POST' AND p.id = l.target_id "
            + "LEFT JOIN article a ON l.target_type = 'ARTICLE' AND a.id = l.target_id "
            + "WHERE (l.target_type = 'POST' AND p.user_id = #{userId} " + "AND p.visibility_status = 'VISIBLE') "
            + "OR (l.target_type = 'ARTICLE' AND a.user_id = #{userId} " + "AND a.visibility_status = 'VISIBLE')")
    long countReceivedByAuthor(@Param("userId") Long userId);
}
