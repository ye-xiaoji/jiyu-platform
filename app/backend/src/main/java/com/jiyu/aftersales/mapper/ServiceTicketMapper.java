package com.jiyu.aftersales.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jiyu.aftersales.entity.ServiceTicketDO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/** 售后工单数据访问；查询条件统一在 Service 层用 Wrapper 组合。 */
@Mapper
public interface ServiceTicketMapper extends BaseMapper<ServiceTicketDO> {
    /** JSONB 必须显式 CAST，否则 PostgreSQL 会把 JacksonTypeHandler 的输出当作 varchar。 */
    @Insert("""
            INSERT INTO service_ticket
                (user_id, product_id, product_title, symptom, error_code, summary, sources, status, admin_note,
                 created_at, updated_at)
            VALUES
                (#{userId}, #{productId}, #{productTitle}, #{symptom}, #{errorCode}, #{summary},
                 CAST(#{sources,typeHandler=com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler} AS jsonb),
                 #{status}, #{adminNote}, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    int insertTicket(ServiceTicketDO ticket);

    @Update("""
            UPDATE service_ticket
            SET status = #{status}, admin_note = #{adminNote}, updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id}
            """)
    int updateStatus(@Param("id") Long id, @Param("status") String status,
            @Param("adminNote") String adminNote);
}
