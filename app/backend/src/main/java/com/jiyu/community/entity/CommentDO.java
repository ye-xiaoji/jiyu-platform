package com.jiyu.community.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyu.common.persistence.BaseDO;
import com.jiyu.community.enums.CommentTargetType;
import com.jiyu.community.enums.ContentVisibilityStatus;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 动态与文章统一评论持久化对象。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("comment")
public class CommentDO extends BaseDO {
    private CommentTargetType targetType;
    private Long targetId;
    private Long parentId;
    private Long userId;
    private String content;
    private ContentVisibilityStatus visibilityStatus;
}
