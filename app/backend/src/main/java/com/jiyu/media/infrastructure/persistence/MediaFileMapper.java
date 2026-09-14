package com.jiyu.media.infrastructure.persistence;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/** 媒体元数据访问接口。 */
@Mapper
public interface MediaFileMapper extends BaseMapper<MediaFileDO> {
  @Select("SELECT * FROM media_file WHERE id = #{id} AND deleted_at IS NULL")
  MediaFileDO selectActiveById(@Param("id") Long id);

  @Select(
      "SELECT (SELECT COUNT(*) FROM post p WHERE p.images::text LIKE CONCAT('%/api/media/', #{id}, '%') "
          + "OR p.video_url = CONCAT('/api/media/', #{id})) + "
          + "(SELECT COUNT(*) FROM article a WHERE a.cover_url = CONCAT('/api/media/', #{id}) "
          + "OR a.content LIKE CONCAT('%/api/media/', #{id}, '%')) + "
          + "(SELECT COUNT(*) FROM sys_user u WHERE u.avatar_url = CONCAT('/api/media/', #{id}))")
  long countReferences(@Param("id") Long id);

  @Select("SELECT * FROM media_file WHERE deleted_at IS NULL ORDER BY created_at DESC")
  List<MediaFileDO> selectActive();

  @Update(
      "UPDATE media_file SET deleted_at = CURRENT_TIMESTAMP, version = version + 1 WHERE id = #{id} AND deleted_at IS NULL")
  int softDelete(@Param("id") Long id);
}
