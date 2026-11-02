package com.jiyu.intent.mapper;
import com.jiyu.intent.entity.PurchaseIntentDO;
import com.jiyu.intent.projection.PurchaseIntentPageRow;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jiyu.intent.enums.PurchaseIntentStatus;
import com.jiyu.intent.enums.PurchaseIntentType;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 购买意愿数据访问接口；待处理唯一索引负责并发幂等。
 */
@Mapper
public interface PurchaseIntentMapper extends BaseMapper<PurchaseIntentDO> {
    @Insert("INSERT INTO purchase_intent "
            + "(user_id, product_id, sku_id, type, message, contact, status, version, created_at, updated_at) "
            + "VALUES (#{userId}, #{productId}, #{skuId}, #{type}, #{message}, #{contact}, 'PENDING', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) "
            + "ON CONFLICT (user_id, product_id, type) WHERE status = 'PENDING' DO NOTHING")
    int insertPending(@Param("userId") Long userId, @Param("productId") Long productId, @Param("skuId") Long skuId,
            @Param("type") PurchaseIntentType type, @Param("message") String message, @Param("contact") String contact);

    IPage<PurchaseIntentPageRow> selectUserPage(IPage<PurchaseIntentPageRow> page, @Param("userId") Long userId);

    IPage<PurchaseIntentPageRow> selectAdminPage(IPage<PurchaseIntentPageRow> page,
            @Param("status") PurchaseIntentStatus status, @Param("type") PurchaseIntentType type,
            @Param("productId") Long productId);

    PurchaseIntentPageRow selectUserById(@Param("id") Long id, @Param("userId") Long userId);

    PurchaseIntentPageRow selectAdminById(@Param("id") Long id);

    @Update("UPDATE purchase_intent SET status = 'CANCELED', version = version + 1, "
            + "updated_at = CURRENT_TIMESTAMP WHERE id = #{id} AND user_id = #{userId} AND status = 'PENDING'")
    int cancelByUser(@Param("id") Long id, @Param("userId") Long userId);

    @Update("UPDATE purchase_intent SET status = #{status}, version = version + 1, "
            + "updated_at = CURRENT_TIMESTAMP WHERE id = #{id} AND status <> #{status}")
    int updateStatus(@Param("id") Long id, @Param("status") PurchaseIntentStatus status);
}
