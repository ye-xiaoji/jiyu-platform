package com.jiyu.order.mapper;
import com.jiyu.order.entity.OrderDO;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.time.Instant;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 订单头数据访问接口。
 */
@Mapper
public interface OrderMapper extends BaseMapper<OrderDO> {
    /**
     * 以数据库原子冲突处理幂等键，避免并发重试重复扣库存。
     */
    @Insert("INSERT INTO orders (user_id, order_no, status, total_price_cents, contact_name, "
            + "contact_email, remark, client_request_id, version, created_at, updated_at) "
            + "VALUES (#{userId}, #{orderNo}, #{status}, #{totalPriceCents}, #{contactName}, "
            + "#{contactEmail}, #{remark}, #{clientRequestId}, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) "
            + "ON CONFLICT DO NOTHING")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertIgnore(OrderDO order);

    /**
     * 仅允许待支付订单原子转为已支付，防止支付与取消并发交叉。
     */
    @Update("UPDATE orders SET status = 'PAID', paid_at = #{paidAt}, version = version + 1, "
            + "updated_at = CURRENT_TIMESTAMP "
            + "WHERE id = #{id} AND user_id = #{userId} AND status = 'PENDING_PAYMENT'")
    int markPaid(@Param("id") Long id, @Param("userId") Long userId, @Param("paidAt") Instant paidAt);

    /**
     * 仅允许待支付订单原子转为已取消，只有成功迁移者可以回补库存。
     */
    @Update("UPDATE orders SET status = 'CANCELLED', version = version + 1, updated_at = CURRENT_TIMESTAMP "
            + "WHERE id = #{id} AND user_id = #{userId} AND status = 'PENDING_PAYMENT'")
    int markCancelled(@Param("id") Long id, @Param("userId") Long userId);

    /**
     * 仅允许已支付订单原子转为已发货，管理员不受用户归属限制。
     */
    @Update("UPDATE orders SET status = 'SHIPPED', version = version + 1, updated_at = CURRENT_TIMESTAMP "
            + "WHERE id = #{id} AND status = 'PAID'")
    int markShipped(@Param("id") Long id);

    /**
     * 仅允许已发货订单原子转为已完成，防止重复完成。
     */
    @Update("UPDATE orders SET status = 'COMPLETED', version = version + 1, updated_at = CURRENT_TIMESTAMP "
            + "WHERE id = #{id} AND status = 'SHIPPED'")
    int markCompleted(@Param("id") Long id);
}
