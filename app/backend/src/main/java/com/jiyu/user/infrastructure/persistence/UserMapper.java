package com.jiyu.user.infrastructure.persistence;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jiyu.admin.infrastructure.persistence.AdminUserPageRow;
import com.jiyu.community.domain.ArticleCategory;
import com.jiyu.user.domain.UserStatus;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/** 用户数据访问接口。 */
@Mapper
public interface UserMapper extends BaseMapper<UserDO> {
  /** 管理端按状态、关键词和白名单排序分页查询；投影不包含密码哈希。 */
  IPage<AdminUserPageRow> selectAdminPage(
      IPage<AdminUserPageRow> page,
      @Param("status") UserStatus status,
      @Param("keyword") String keyword,
      @Param("sort") String sort);

  /** 管理端只允许 NORMAL 与 DISABLED 之间的条件迁移。 */
  @Update(
      "UPDATE sys_user SET status = #{nextStatus}, version = version + 1, "
          + "updated_at = CURRENT_TIMESTAMP WHERE id = #{id} AND status = #{currentStatus}")
  int updateAdminStatus(
      @Param("id") Long id,
      @Param("currentStatus") UserStatus currentStatus,
      @Param("nextStatus") UserStatus nextStatus);

  /** 按用户名优先、邮箱其次执行大小写不敏感查询。 */
  @Select(
      "SELECT * FROM sys_user WHERE LOWER(username) = LOWER(#{identifier}) "
          + "ORDER BY id LIMIT 1")
  UserDO selectForAuthByUsername(@Param("identifier") String identifier);

  /** 按邮箱执行大小写不敏感查询。 */
  @Select("SELECT * FROM sys_user WHERE LOWER(email) = LOWER(#{email}) ORDER BY id LIMIT 1")
  UserDO selectForAuthByEmail(@Param("email") String email);

  @Update(
      "UPDATE sys_user SET nickname = #{nickname}, avatar_url = #{avatarUrl}, bio = #{bio}, "
          + "tech_direction = #{techDirection}, "
          + "version = version + 1, updated_at = CURRENT_TIMESTAMP WHERE id = #{id}")
  int updateProfile(
      @Param("id") Long id,
      @Param("nickname") String nickname,
      @Param("avatarUrl") String avatarUrl,
      @Param("bio") String bio,
      @Param("techDirection") ArticleCategory techDirection);

  @Update(
      "UPDATE sys_user SET password_hash = #{passwordHash}, must_change_password = FALSE, "
          + "version = version + 1, "
          + "updated_at = CURRENT_TIMESTAMP WHERE id = #{id}")
  int updatePassword(@Param("id") Long id, @Param("passwordHash") String passwordHash);

  @Update(
      "UPDATE sys_user SET email = #{email}, email_verified = TRUE, "
          + "status = CASE WHEN status = 'UNVERIFIED' THEN 'NORMAL' ELSE status END, "
          + "version = version + 1, updated_at = CURRENT_TIMESTAMP WHERE id = #{id}")
  int updateEmail(@Param("id") Long id, @Param("email") String email);

  @Update(
      "UPDATE sys_user SET password_hash = #{passwordHash}, email_verified = CASE "
          + "WHEN status = 'UNVERIFIED' THEN TRUE ELSE email_verified END, "
          + "must_change_password = FALSE, "
          + "status = CASE WHEN status = 'UNVERIFIED' THEN 'NORMAL' ELSE status END, "
          + "version = version + 1, updated_at = CURRENT_TIMESTAMP WHERE id = #{id}")
  int resetPassword(@Param("id") Long id, @Param("passwordHash") String passwordHash);
}
