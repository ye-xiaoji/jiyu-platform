package com.jiyu.cart.mapper;
import com.jiyu.cart.entity.CartItemDO;
import com.jiyu.cart.projection.CartItemRow;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 购物车条目数据访问接口。
 */
@Mapper
public interface CartItemMapper extends BaseMapper<CartItemDO> {
    /**
     * 原子合并同一用户与 SKU 的数量；条件同时限制库存和单项购买上限。
     */
    @Update("UPDATE cart_item SET quantity = quantity + #{quantity}, version = version + 1, "
            + "updated_at = CURRENT_TIMESTAMP WHERE user_id = #{userId} AND sku_id = #{skuId} "
            + "AND quantity + #{quantity} <= #{maxQuantity}")
    int incrementQuantity(@Param("userId") Long userId, @Param("skuId") Long skuId,
            @Param("quantity") int quantity, @Param("maxQuantity") int maxQuantity);

    /**
     * 首次加购采用冲突忽略，冲突后由调用方转入原子递增路径。
     */
    @Insert("INSERT INTO cart_item (user_id, sku_id, quantity, version, created_at, updated_at) "
            + "VALUES (#{userId}, #{skuId}, #{quantity}, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) "
            + "ON CONFLICT (user_id, sku_id) DO NOTHING")
    int insertIgnore(@Param("userId") Long userId, @Param("skuId") Long skuId, @Param("quantity") int quantity);

    /**
     * 按用户读取购物车，并关联实时商品与 SKU 字段。
     */
    List<CartItemRow> selectRowsByUserId(@Param("userId") Long userId);

    /**
     * 下单时锁住用户购物车，避免同一批条目被并发订单重复消费。
     */
    List<CartItemDO> selectForUpdateByUserId(@Param("userId") Long userId);
}
