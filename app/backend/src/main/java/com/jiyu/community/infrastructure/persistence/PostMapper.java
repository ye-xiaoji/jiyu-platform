package com.jiyu.community.infrastructure.persistence;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;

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
}
