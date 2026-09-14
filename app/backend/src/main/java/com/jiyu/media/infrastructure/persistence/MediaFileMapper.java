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
      "SELECT (SELECT COUNT(*) FROM post p WHERE p.images::text ~ ('/api/media/' || #{id} || '([^0-9]|$)') "
          + "OR p.video_url = CONCAT('/api/media/', #{id})) + "
          + "(SELECT COUNT(*) FROM article a WHERE a.cover_url = CONCAT('/api/media/', #{id}) "
          + "OR a.content ~ ('/api/media/' || #{id} || '([^0-9]|$)')) + "
          + "(SELECT COUNT(*) FROM sys_user u WHERE u.avatar_url = CONCAT('/api/media/', #{id}))")
  long countReferences(@Param("id") Long id);

  @Select(
      "SELECT 'POST' AS target_type, p.id AS target_id, "
          + "LEFT(REGEXP_REPLACE(COALESCE(p.text, ''), '\\s+', ' ', 'g'), 120) AS title, "
          + "('/posts/' || p.id) AS url FROM post p "
          + "WHERE p.images::text ~ ('/api/media/' || #{id} || '([^0-9]|$)') "
          + "OR p.video_url = CONCAT('/api/media/', #{id}) "
          + "UNION ALL "
          + "SELECT 'ARTICLE' AS target_type, a.id AS target_id, a.title AS title, "
          + "('/articles/' || a.id) AS url FROM article a "
          + "WHERE a.cover_url = CONCAT('/api/media/', #{id}) "
          + "OR a.content ~ ('/api/media/' || #{id} || '([^0-9]|$)') "
          + "UNION ALL "
          + "SELECT 'USER' AS target_type, u.id AS target_id, COALESCE(u.nickname, u.username) AS title, "
          + "'/me' AS url FROM sys_user u WHERE u.avatar_url = CONCAT('/api/media/', #{id})")
  List<MediaReferenceRow> selectReferences(@Param("id") Long id);

  @Select("SELECT username FROM sys_user WHERE id = #{id}")
  String selectOwnerUsername(@Param("id") Long id);

  @Select("SELECT * FROM media_file WHERE deleted_at IS NULL ORDER BY created_at DESC")
  List<MediaFileDO> selectActive();

  @Update(
      "UPDATE media_file SET deleted_at = CURRENT_TIMESTAMP, version = version + 1 WHERE id = #{id} AND deleted_at IS NULL")
  int softDelete(@Param("id") Long id);
}
