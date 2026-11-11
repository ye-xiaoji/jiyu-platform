package com.jiyu.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jiyu.product.dto.ProductQuery;
import com.jiyu.product.entity.ProductDO;
import com.jiyu.product.projection.ProductAdminPageRow;
import com.jiyu.product.projection.ProductPageRow;
import org.apache.ibatis.annotations.Mapper;
import com.fasterxml.jackson.databind.JsonNode;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 商品数据访问接口。
 */
@Mapper
public interface ProductMapper extends BaseMapper<ProductDO> {
    /**
     * 通过白名单排序执行商品聚合分页查询。
     */
    IPage<ProductPageRow> selectPageQuery(IPage<ProductPageRow> page, @Param("query") ProductQuery query);

    /**
     * 管理端商品分页查询允许查看全部销售状态和推荐状态。
     */
    IPage<ProductAdminPageRow> selectAdminPageQuery(IPage<ProductAdminPageRow> page,
            @Param("categoryId") Long categoryId, @Param("status") String status,
            @Param("recommended") Boolean recommended);

    /**
     * 商品编辑沿用版本条件，防止后台并发编辑静默覆盖。
     */
    @Update("UPDATE product SET title = #{title}, subtitle = #{subtitle}, brand = #{brand}, "
            + "category_id = #{categoryId}, cover_url = #{coverUrl}, images = CAST(#{images, typeHandler=com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler} AS jsonb), "
            + "video_url = #{videoUrl}, description = #{description}, params = CAST(#{params, typeHandler=com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler} AS jsonb), "
            + "scenario = #{scenario}, status = #{status}, version = version + 1, "
            + "updated_at = CURRENT_TIMESTAMP WHERE id = #{id} AND version = #{version}")
    int updateAdminProduct(@Param("id") Long id, @Param("version") Long version, @Param("title") String title,
            @Param("subtitle") String subtitle, @Param("brand") String brand, @Param("categoryId") Long categoryId,
            @Param("coverUrl") String coverUrl, @Param("images") JsonNode images, @Param("videoUrl") String videoUrl,
            @Param("description") String description, @Param("params") JsonNode params,
            @Param("scenario") String scenario, @Param("status") String status);

    /**
     * 推荐标记只改变推荐列与版本，不触碰销量和收藏数。
     */
    @Update("UPDATE product SET recommended = #{recommended}, version = version + 1, "
            + "updated_at = CURRENT_TIMESTAMP WHERE id = #{id} AND version = #{version} "
            + "AND recommended <> #{recommended}")
    int updateRecommendation(@Param("id") Long id, @Param("version") Long version,
            @Param("recommended") Boolean recommended);

    /** 计数不参与内容编辑乐观锁；保留原子加减与下限保护。 */
    @Update("UPDATE product SET favorite_count = favorite_count + 1 WHERE id = #{id}")
    int incrementFavoriteCount(@Param("id") Long id);

    /** 计数不参与内容编辑乐观锁；保留原子加减与下限保护。 */
    @Update("UPDATE product SET favorite_count = GREATEST(favorite_count - 1, 0) WHERE id = #{id}")
    int decrementFavoriteCount(@Param("id") Long id);

    /** 支付成功后原子累计销量，保留更新时间但不参与内容编辑乐观锁。 */
    @Update("UPDATE product SET sales = sales + #{quantity}, "
            + "updated_at = CURRENT_TIMESTAMP WHERE id = #{id}")
    int incrementSales(@Param("id") Long id, @Param("quantity") int quantity);
}
