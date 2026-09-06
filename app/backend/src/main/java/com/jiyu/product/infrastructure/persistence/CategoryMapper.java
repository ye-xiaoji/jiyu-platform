package com.jiyu.product.infrastructure.persistence;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/** 分类数据访问接口。 */
@Mapper
public interface CategoryMapper extends BaseMapper<CategoryDO> {}
