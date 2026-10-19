package com.jiyu.admin.infrastructure.persistence;

import org.apache.ibatis.annotations.Mapper;

/**
 * 管理端概览聚合查询。
 */
@Mapper
public interface AdminOverviewMapper {
    AdminOverviewRow selectOverview();
}
