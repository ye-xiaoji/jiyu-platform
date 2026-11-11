package com.jiyu.admin.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jiyu.admin.projection.AdminUserPageRow;
import com.jiyu.user.enums.UserStatus;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 管理端用户分页读取，不包含密码哈希。 */
@Mapper
public interface AdminUserQueryMapper {
    IPage<AdminUserPageRow> selectAdminPage(IPage<AdminUserPageRow> page, @Param("status") UserStatus status,
            @Param("keyword") String keyword, @Param("sort") String sort);
}
