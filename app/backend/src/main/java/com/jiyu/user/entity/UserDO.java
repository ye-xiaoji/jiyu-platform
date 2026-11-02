package com.jiyu.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyu.common.persistence.BaseDO;
import com.jiyu.community.enums.ArticleCategory;
import com.jiyu.user.enums.UserRole;
import com.jiyu.user.enums.UserStatus;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户表数据对象。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class UserDO extends BaseDO {
    private String username;
    private String email;
    private String passwordHash;
    private String nickname;
    private UserRole role;
    private UserStatus status;
    private Boolean emailVerified;
    private Boolean mustChangePassword;
    private String avatarUrl;
    private String bio;
    private ArticleCategory techDirection;
}
