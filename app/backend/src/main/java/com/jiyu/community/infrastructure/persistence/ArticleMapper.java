package com.jiyu.community.infrastructure.persistence;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/** 技术文章数据访问接口。 */
@Mapper
public interface ArticleMapper extends BaseMapper<ArticleDO> {}
