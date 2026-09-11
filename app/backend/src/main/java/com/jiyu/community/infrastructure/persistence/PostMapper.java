package com.jiyu.community.infrastructure.persistence;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/** 动态数据访问接口。 */
@Mapper
public interface PostMapper extends BaseMapper<PostDO> {
  /** PostgreSQL 不会隐式把图片 JSON 字符串转换为 JSONB，显式转换保障媒体数组落库。 */
  @Insert(
      "INSERT INTO post (user_id, type, text, images, video_url, version, created_at, updated_at) "
          + "VALUES (#{userId}, #{type}, #{text}, CAST(#{images} AS jsonb), #{videoUrl}, 0, "
          + "CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)")
  @Options(useGeneratedKeys = true, keyProperty = "id")
  int insertCommunityPost(PostDO post);

  @Update(
      "UPDATE post SET type = #{type}, text = #{text}, images = CAST(#{images} AS jsonb), "
          + "video_url = #{videoUrl}, updated_at = CURRENT_TIMESTAMP, version = version + 1 "
          + "WHERE id = #{id} AND user_id = #{userId}")
  int updateCommunityPost(
      @Param("id") Long id,
      @Param("userId") Long userId,
      @Param("type") com.jiyu.community.domain.PostType type,
      @Param("text") String text,
      @Param("images") String images,
      @Param("videoUrl") String videoUrl);

  @Update("UPDATE post SET like_count = like_count + 1, version = version + 1 WHERE id = #{id}")
  int incrementLikeCount(@Param("id") Long id);

  @Update(
      "UPDATE post SET like_count = GREATEST(like_count - 1, 0), version = version + 1 WHERE id = #{id}")
  int decrementLikeCount(@Param("id") Long id);

  @Update(
      "UPDATE post SET favorite_count = favorite_count + 1, version = version + 1 WHERE id = #{id}")
  int incrementFavoriteCount(@Param("id") Long id);

  @Update(
      "UPDATE post SET favorite_count = GREATEST(favorite_count - 1, 0), version = version + 1 WHERE id = #{id}")
  int decrementFavoriteCount(@Param("id") Long id);
}
