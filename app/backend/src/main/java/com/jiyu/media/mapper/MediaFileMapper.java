package com.jiyu.media.mapper;
import com.jiyu.media.entity.MediaFileDO;
import com.jiyu.media.projection.MediaOwnerRow;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.List;
import java.time.Instant;
import com.jiyu.media.enums.MediaType;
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

    @Select("<script>SELECT id, username FROM sys_user WHERE id IN "
            + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>" + "</script>")
    List<MediaOwnerRow> selectOwnerUsernames(@Param("ids") List<Long> ids);

    @Select("SELECT * FROM media_file WHERE deleted_at IS NULL ORDER BY created_at DESC, id DESC")
    List<MediaFileDO> selectActive();

    // 孤儿筛选和条件软删共用关系表谓词，隐藏内容不影响引用保护。
    String REFERENCED = "EXISTS (SELECT 1 FROM media_reference r WHERE r.media_id = m.id)";
    String ADMIN_WHERE = " WHERE m.deleted_at IS NULL "
            + "<if test='type != null'> AND m.media_type = #{type} </if>"
            + "<if test='orphan != null'><choose><when test='orphan'> AND NOT " + REFERENCED
            + "</when><otherwise> AND " + REFERENCED + "</otherwise></choose></if>";

    @Select("<script>SELECT m.* FROM media_file m" + ADMIN_WHERE
            + " ORDER BY <choose><when test=\"sort == 'created_asc'\">m.created_at ASC, m.id ASC</when>"
            + "<otherwise>m.created_at DESC, m.id DESC</otherwise></choose> LIMIT #{limit} OFFSET #{offset}</script>")
    List<MediaFileDO> selectAdminPage(@Param("offset") long offset, @Param("limit") int limit,
            @Param("type") MediaType type, @Param("orphan") Boolean orphan, @Param("sort") String sort);

    @Select("<script>SELECT COUNT(*) FROM media_file m" + ADMIN_WHERE + "</script>")
    long countAdmin(@Param("type") MediaType type, @Param("orphan") Boolean orphan);

    @Select("SELECT m.* FROM media_file m WHERE m.deleted_at IS NULL AND m.created_at < #{cutoff} AND NOT "
            + REFERENCED + " ORDER BY m.created_at DESC, m.id DESC")
    List<MediaFileDO> selectOrphansBefore(@Param("cutoff") Instant cutoff);

    @Update("UPDATE media_file SET deleted_at = CURRENT_TIMESTAMP, version = version + 1 WHERE id = #{id} AND deleted_at IS NULL")
    int softDelete(@Param("id") Long id);

    // 候选列表只是快照；把完整引用谓词放进删除决策，保护快照后已提交的新引用。
    @Update("UPDATE media_file m SET deleted_at = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP, "
            + "version = version + 1 WHERE m.id = #{id} AND m.deleted_at IS NULL "
            + "AND NOT " + REFERENCED)
    int softDeleteIfOrphan(@Param("id") Long id);
}
