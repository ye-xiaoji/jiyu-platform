package com.jiyu.order.mapper;
import com.jiyu.order.entity.OrderItemDO;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;

/**
 * 订单明细数据访问接口。
 */
@Mapper
public interface OrderItemMapper extends BaseMapper<OrderItemDO> {
    /**
     * PostgreSQL 不会自动把 JacksonTypeHandler 的 varchar 参数转换为 JSONB，显式转换保证快照落库。
     */
    @Insert("INSERT INTO order_item (order_id, sku_id, product_id, title_snapshot, cover_url_snapshot, "
            + "spec_label_snapshot, spec_snapshot, price_cents_snapshot, quantity, version, "
            + "created_at, updated_at) VALUES (#{orderId}, #{skuId}, #{productId}, #{titleSnapshot}, "
            + "#{coverUrlSnapshot}, #{specLabelSnapshot}, "
            + "CAST(#{specSnapshot, typeHandler=com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler} AS jsonb), "
            + "#{priceCentsSnapshot}, #{quantity}, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertSnapshot(OrderItemDO item);
}
