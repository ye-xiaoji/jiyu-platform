package com.jiyu.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.jiyu.product.entity.CategoryDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/**
 * 分类数据访问接口。
 */
@Mapper
public interface CategoryMapper extends BaseMapper<CategoryDO> {
    /**
     * 按主键读取分类名称，避免为详情复用商品聚合查询。
     */
    @Select("SELECT name FROM product_category WHERE id = #{id}")
    String selectNameById(Long id);
}
