package com.jiyu.community.mapper;
import com.jiyu.community.entity.PostDO;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jiyu.community.enums.ContentVisibilityStatus;
import com.jiyu.community.enums.HelpStatus;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import com.fasterxml.jackson.databind.JsonNode;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 动态数据访问接口。
 */
@Mapper
public interface PostMapper extends BaseMapper<PostDO> {
    IPage<PostDO> selectPageBySort(IPage<PostDO> page, @Param("authorId") Long authorId, @Param("sort") String sort);

    /**
     * PostgreSQL 不会隐式把图片 JSON 字符串转换为 JSONB，显式转换保障媒体数组落库。
     */
    @Insert("INSERT INTO post (user_id, type, help_status, text, images, video_url, version, created_at, updated_at) "
            + "VALUES (#{userId}, #{type}, #{helpStatus}, #{text}, CAST(#{images, typeHandler=com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler} AS jsonb), #{videoUrl}, 0, "
            + "CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertCommunityPost(PostDO post);

    @Update("UPDATE post SET type = #{type}, text = #{text}, images = CAST(#{images, typeHandler=com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler} AS jsonb), "
            + "video_url = #{videoUrl}, help_status = #{helpStatus}, "
            + "updated_at = CURRENT_TIMESTAMP, version = version + 1 "
            + "WHERE id = #{id} AND user_id = #{userId} AND visibility_status = 'VISIBLE'")
    int updateCommunityPost(@Param("id") Long id, @Param("userId") Long userId,
            @Param("type") com.jiyu.community.enums.PostType type, @Param("text") String text,
            @Param("images") JsonNode images, @Param("videoUrl") String videoUrl,
            @Param("helpStatus") HelpStatus helpStatus);

    /**
     * 仅作者可幂等切换 HELP 动态状态；重复设置不更新版本和时间。
     */
    @Update("UPDATE post SET help_status = #{status}, updated_at = CURRENT_TIMESTAMP, "
            + "version = version + 1 WHERE id = #{id} AND user_id = #{userId} "
            + "AND type = 'HELP' AND visibility_status = 'VISIBLE' " + "AND help_status IS DISTINCT FROM #{status}")
    int updateHelpStatus(@Param("id") Long id, @Param("userId") Long userId, @Param("status") HelpStatus status);

    /**
     * 重复隐藏或恢复不更新版本和审计时间，保证状态操作本身幂等。
     */
    @Update("UPDATE post SET visibility_status = #{status}, updated_at = CURRENT_TIMESTAMP, "
            + "version = version + 1 WHERE id = #{id} AND visibility_status <> #{status}")
    int updateVisibility(@Param("id") Long id, @Param("status") ContentVisibilityStatus status);

    /** 计数不参与内容编辑乐观锁；保留原子加减与下限保护。 */
    @Update("UPDATE post SET like_count = like_count + 1 WHERE id = #{id}")
    int incrementLikeCount(@Param("id") Long id);

    /** 计数不参与内容编辑乐观锁；保留原子加减与下限保护。 */
    @Update("UPDATE post SET like_count = GREATEST(like_count - 1, 0) WHERE id = #{id}")
    int decrementLikeCount(@Param("id") Long id);

    /** 计数不参与内容编辑乐观锁；保留原子加减与下限保护。 */
    @Update("UPDATE post SET favorite_count = favorite_count + 1 WHERE id = #{id}")
    int incrementFavoriteCount(@Param("id") Long id);

    /** 计数不参与内容编辑乐观锁；保留原子加减与下限保护。 */
    @Update("UPDATE post SET favorite_count = GREATEST(favorite_count - 1, 0) WHERE id = #{id}")
    int decrementFavoriteCount(@Param("id") Long id);
}
