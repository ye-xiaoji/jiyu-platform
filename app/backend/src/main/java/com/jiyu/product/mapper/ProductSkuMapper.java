package com.jiyu.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jiyu.product.entity.ProductSkuDO;
import org.apache.ibatis.annotations.Mapper;
import com.fasterxml.jackson.databind.JsonNode;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * SKU 数据访问接口。
 */
@Mapper
public interface ProductSkuMapper extends BaseMapper<ProductSkuDO> {
    /**
     * SKU 价格、库存和状态统一走版本条件，库存值由参数校验保证非负。
     */
    @Update("UPDATE product_sku SET spec_label = #{specLabel}, spec = CAST(#{spec, typeHandler=com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler} AS jsonb), "
            + "price_cents = #{priceCents}, stock = #{stock}, status = #{status}, "
            + "version = version + 1, updated_at = CURRENT_TIMESTAMP "
            + "WHERE id = #{id} AND product_id = #{productId} AND version = #{version}")
    int updateAdminSku(@Param("id") Long id, @Param("productId") Long productId, @Param("version") Long version,
            @Param("specLabel") String specLabel, @Param("spec") JsonNode spec, @Param("priceCents") Long priceCents,
            @Param("stock") Integer stock, @Param("status") String status);

    /**
     * 按当前库存和状态原子扣减，不依赖管理员编辑版本；仍递增库存版本。
     */
    @Update("UPDATE product_sku SET stock = stock - #{quantity}, version = version + 1, "
            + "updated_at = CURRENT_TIMESTAMP " + "WHERE id = #{id} AND stock >= #{quantity} "
            + "AND status = 'ENABLED'")
    int deductStock(@Param("id") Long id, @Param("quantity") int quantity);

    /**
     * 取消订单在事务内回补库存，并限制业务库存上限。
     */
    @Update("UPDATE product_sku SET stock = LEAST(stock + #{quantity}, #{maxStock}), version = version + 1, "
            + "updated_at = CURRENT_TIMESTAMP WHERE id = #{id}")
    int restoreStock(@Param("id") Long id, @Param("quantity") int quantity, @Param("maxStock") int maxStock);
}
