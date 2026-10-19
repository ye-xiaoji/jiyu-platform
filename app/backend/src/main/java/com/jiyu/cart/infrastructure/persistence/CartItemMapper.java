package com.jiyu.cart.infrastructure.persistence;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 购物车条目数据访问接口。
 */
@Mapper
public interface CartItemMapper extends BaseMapper<CartItemDO> {
    /**
     * 按用户读取购物车，并关联实时商品与 SKU 字段。
     */
    List<CartItemRow> selectRowsByUserId(@Param("userId") Long userId);

    /**
     * 下单时锁住用户购物车，避免同一批条目被并发订单重复消费。
     */
    List<CartItemDO> selectForUpdateByUserId(@Param("userId") Long userId);
}
