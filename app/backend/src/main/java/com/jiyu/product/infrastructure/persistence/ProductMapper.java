package com.jiyu.product.infrastructure.persistence;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jiyu.product.web.ProductQuery;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 商品数据访问接口。 */
@Mapper
public interface ProductMapper extends BaseMapper<ProductDO> {
  /** 通过白名单排序执行商品聚合分页查询。 */
  IPage<ProductPageRow> selectPageQuery(
      IPage<ProductPageRow> page, @Param("query") ProductQuery query);
}
