package com.jiyu.community.infrastructure.persistence;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/** 技术文章数据访问接口。 */
@Mapper
public interface ArticleMapper extends BaseMapper<ArticleDO> {
  @Update("UPDATE article SET like_count = like_count + 1, version = version + 1 WHERE id = #{id}")
  int incrementLikeCount(@Param("id") Long id);

  @Update(
      "UPDATE article SET like_count = GREATEST(like_count - 1, 0), version = version + 1 WHERE id = #{id}")
  int decrementLikeCount(@Param("id") Long id);

  @Update(
      "UPDATE article SET favorite_count = favorite_count + 1, version = version + 1 WHERE id = #{id}")
  int incrementFavoriteCount(@Param("id") Long id);

  @Update(
      "UPDATE article SET favorite_count = GREATEST(favorite_count - 1, 0), version = version + 1 WHERE id = #{id}")
  int decrementFavoriteCount(@Param("id") Long id);
}
