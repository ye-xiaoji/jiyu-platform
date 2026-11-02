package com.jiyu.interaction.mapper;
import com.jiyu.interaction.entity.FavoriteDO;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jiyu.interaction.enums.FavoriteTargetType;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 收藏关系数据访问接口。
 */
@Mapper
public interface FavoriteMapper extends BaseMapper<FavoriteDO> {
    /**
     * 收藏切换按用户和目标串行，避免两个冲突插入随后都尝试删除而丢失一次切换。
     */
    @Select("SELECT 1 FROM pg_advisory_xact_lock(hashtextextended("
            + "CONCAT('favorite:', #{userId}, ':', #{targetType}, ':', #{targetId}), 0))")
    int lockToggle(@Param("userId") Long userId, @Param("targetType") FavoriteTargetType targetType,
            @Param("targetId") Long targetId);

    /**
     * 唯一约束把并发重复收藏收敛为一次插入，返回 0 表示关系已存在。
     */
    @Insert("INSERT INTO favorite (user_id, target_type, target_id, version, created_at, updated_at) "
            + "VALUES (#{userId}, #{targetType}, #{targetId}, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) "
            + "ON CONFLICT (user_id, target_type, target_id) DO NOTHING")
    int insertIgnore(@Param("userId") Long userId, @Param("targetType") FavoriteTargetType targetType,
            @Param("targetId") Long targetId);

    @Delete("DELETE FROM favorite WHERE user_id = #{userId} AND target_type = #{targetType} "
            + "AND target_id = #{targetId}")
    int deleteByUserTarget(@Param("userId") Long userId, @Param("targetType") FavoriteTargetType targetType,
            @Param("targetId") Long targetId);

    @Delete("DELETE FROM favorite WHERE target_type = #{targetType} AND target_id = #{targetId}")
    int deleteByTarget(@Param("targetType") FavoriteTargetType targetType, @Param("targetId") Long targetId);

    @Delete("DELETE FROM favorite WHERE target_type = #{targetType} AND target_id = #{targetId}")
    int deleteByTargetRaw(@Param("targetType") String targetType, @Param("targetId") Long targetId);
}
