package com.jiyu.media.mapper;

import com.jiyu.media.projection.MediaReferenceRow;
import java.util.List;
import org.apache.ibatis.annotations.*;

/** 引用表是媒体保护及孤儿判定的唯一引用来源。 */
@Mapper
public interface MediaReferenceMapper {
    @Delete("DELETE FROM media_reference WHERE target_type = #{targetType} AND target_id = #{targetId}")
    int deleteByTarget(@Param("targetType") String targetType, @Param("targetId") Long targetId);

    @Insert("INSERT INTO media_reference (media_id, target_type, target_id) VALUES (#{mediaId}, #{targetType}, #{targetId}) ON CONFLICT DO NOTHING")
    int insertIgnore(@Param("mediaId") Long mediaId, @Param("targetType") String targetType, @Param("targetId") Long targetId);

    @Select("SELECT COUNT(*) FROM media_reference WHERE media_id = #{mediaId}")
    long countReferences(@Param("mediaId") Long mediaId);

    @Select("SELECT EXISTS (SELECT 1 FROM media_reference WHERE media_id = #{mediaId})")
    boolean existsReferenced(@Param("mediaId") Long mediaId);

    @Select("<script>SELECT media_id, COUNT(*) AS reference_count FROM media_reference WHERE media_id IN "
            + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach> GROUP BY media_id</script>")
    List<com.jiyu.media.projection.MediaReferenceCountRow> selectCountsByMediaIds(@Param("ids") List<Long> ids);

    @Select("<script>SELECT r.media_id, r.target_type, p.id AS target_id, "
            + "LEFT(REGEXP_REPLACE(COALESCE(p.text, ''), '\\s+', ' ', 'g'), 120) AS title, "
            + "('/posts/' || p.id) AS url FROM media_reference r INNER JOIN post p ON r.target_type = 'POST' AND r.target_id = p.id WHERE r.media_id IN "
            + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach> UNION ALL "
            + "SELECT r.media_id, r.target_type, a.id AS target_id, a.title, ('/articles/' || a.id) AS url "
            + "FROM media_reference r INNER JOIN article a ON r.target_type = 'ARTICLE' AND r.target_id = a.id WHERE r.media_id IN "
            + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach> UNION ALL "
            + "SELECT r.media_id, r.target_type, u.id AS target_id, COALESCE(u.nickname, u.username) AS title, '/me' AS url "
            + "FROM media_reference r INNER JOIN sys_user u ON r.target_type = 'USER' AND r.target_id = u.id WHERE r.media_id IN "
            + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach> UNION ALL "
            + "SELECT r.media_id, r.target_type, p.id AS target_id, p.title, ('/products/' || p.id) AS url "
            + "FROM media_reference r INNER JOIN product p ON r.target_type = 'PRODUCT' AND r.target_id = p.id WHERE r.media_id IN "
            + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    List<MediaReferenceRow> selectReferencesByMediaIds(@Param("ids") List<Long> ids);
}
