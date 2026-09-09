package com.jiyu.user.infrastructure.persistence;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/** 用户数据访问接口。 */
@Mapper
public interface UserMapper extends BaseMapper<UserDO> {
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
          + "version = version + 1, updated_at = CURRENT_TIMESTAMP WHERE id = #{id}")
  int updateProfile(
      @Param("id") Long id,
      @Param("nickname") String nickname,
      @Param("avatarUrl") String avatarUrl,
      @Param("bio") String bio);

  @Update(
      "UPDATE sys_user SET password_hash = #{passwordHash}, version = version + 1, "
          + "updated_at = CURRENT_TIMESTAMP WHERE id = #{id}")
  int updatePassword(@Param("id") Long id, @Param("passwordHash") String passwordHash);
}
