package com.jiyu.user.infrastructure.persistence;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/** 用户数据访问接口。 */
@Mapper
public interface UserMapper extends BaseMapper<UserDO> {}
