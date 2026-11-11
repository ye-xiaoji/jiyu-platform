package com.jiyu.order.mapper;
import com.jiyu.order.entity.OrderItemDO;
import com.jiyu.order.projection.OrderItemQuantityRow;
import java.util.List;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 订单明细数据访问接口。
 */
@Mapper
public interface OrderItemMapper extends BaseMapper<OrderItemDO> {
    /** 列表按本页订单一次汇总数量，调用方保证集合非空。 */
    @Select({"<script>",
            "SELECT order_id, SUM(quantity)::integer AS quantity FROM order_item WHERE order_id IN",
            "<foreach collection='orderIds' item='id' open='(' separator=',' close=')'>#{id}</foreach>",
            "GROUP BY order_id", "</script>"})
    List<OrderItemQuantityRow> sumQuantities(@Param("orderIds") List<Long> orderIds);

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
