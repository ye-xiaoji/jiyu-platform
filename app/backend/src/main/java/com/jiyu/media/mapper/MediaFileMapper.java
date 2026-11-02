package com.jiyu.media.mapper;
import com.jiyu.media.entity.MediaFileDO;
import com.jiyu.media.projection.MediaOwnerRow;
import com.jiyu.media.projection.MediaReferenceRow;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 媒体元数据访问接口。
 */
@Mapper
public interface MediaFileMapper extends BaseMapper<MediaFileDO> {
    @Select("SELECT * FROM media_file WHERE id = #{id} AND deleted_at IS NULL")
    MediaFileDO selectActiveById(@Param("id") Long id);

    @Select("SELECT (SELECT COUNT(*) FROM post p WHERE p.images::text ~ ('/api/media/' || #{id} || '([^0-9]|$)') "
            + "OR p.video_url = CONCAT('/api/media/', #{id})) + "
            + "(SELECT COUNT(*) FROM article a WHERE a.cover_url = CONCAT('/api/media/', #{id}) "
            + "OR a.content ~ ('/api/media/' || #{id} || '([^0-9]|$)')) + "
            + "(SELECT COUNT(*) FROM sys_user u WHERE u.avatar_url = CONCAT('/api/media/', #{id}))")
    long countReferences(@Param("id") Long id);

    @Select("<script>" + "SELECT m.id AS media_id, 'POST' AS target_type, p.id AS target_id, "
            + "LEFT(REGEXP_REPLACE(COALESCE(p.text, ''), '\\s+', ' ', 'g'), 120) AS title, "
            + "('/posts/' || p.id) AS url FROM media_file m CROSS JOIN post p " + "WHERE m.id IN "
            + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach> "
            + "AND (p.images::text ~ ('/api/media/' || m.id || '([^0-9]|$)') "
            + "OR p.video_url = CONCAT('/api/media/', m.id)) " + "UNION ALL "
            + "SELECT m.id AS media_id, 'ARTICLE' AS target_type, a.id AS target_id, a.title AS title, "
            + "('/articles/' || a.id) AS url FROM media_file m CROSS JOIN article a " + "WHERE m.id IN "
            + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach> "
            + "AND (a.cover_url = CONCAT('/api/media/', m.id) "
            + "OR a.content ~ ('/api/media/' || m.id || '([^0-9]|$)')) " + "UNION ALL "
            + "SELECT m.id AS media_id, 'USER' AS target_type, u.id AS target_id, "
            + "COALESCE(u.nickname, u.username) AS title, '/me' AS url FROM media_file m CROSS JOIN sys_user u "
            + "WHERE m.id IN " + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach> "
            + "AND u.avatar_url = CONCAT('/api/media/', m.id)" + "</script>")
    List<MediaReferenceRow> selectReferencesByMediaIds(@Param("ids") List<Long> ids);

    @Select("<script>SELECT id, username FROM sys_user WHERE id IN "
            + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>" + "</script>")
    List<MediaOwnerRow> selectOwnerUsernames(@Param("ids") List<Long> ids);

    @Select("SELECT * FROM media_file WHERE deleted_at IS NULL ORDER BY created_at DESC")
    List<MediaFileDO> selectActive();

    @Update("UPDATE media_file SET deleted_at = CURRENT_TIMESTAMP, version = version + 1 WHERE id = #{id} AND deleted_at IS NULL")
    int softDelete(@Param("id") Long id);

    // 候选列表只是快照；把完整引用谓词放进删除决策，保护快照后已提交的新引用。
    @Update("UPDATE media_file m SET deleted_at = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP, "
            + "version = version + 1 WHERE m.id = #{id} AND m.deleted_at IS NULL "
            + "AND NOT EXISTS (SELECT 1 FROM post p WHERE "
            + "p.images::text ~ ('/api/media/' || m.id || '([^0-9]|$)') "
            + "OR p.video_url = CONCAT('/api/media/', m.id)) " + "AND NOT EXISTS (SELECT 1 FROM article a WHERE "
            + "a.cover_url = CONCAT('/api/media/', m.id) " + "OR a.content ~ ('/api/media/' || m.id || '([^0-9]|$)')) "
            + "AND NOT EXISTS (SELECT 1 FROM sys_user u WHERE " + "u.avatar_url = CONCAT('/api/media/', m.id))")
    int softDeleteIfOrphan(@Param("id") Long id);
}
