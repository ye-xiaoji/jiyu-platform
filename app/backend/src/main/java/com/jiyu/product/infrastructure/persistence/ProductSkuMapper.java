package com.jiyu.product.infrastructure.persistence;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/** SKU 数据访问接口。 */
@Mapper
public interface ProductSkuMapper extends BaseMapper<ProductSkuDO> {}
