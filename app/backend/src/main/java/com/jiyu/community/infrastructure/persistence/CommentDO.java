package com.jiyu.community.infrastructure.persistence;

import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyu.common.persistence.BaseDO;
import com.jiyu.community.domain.CommentTargetType;
import com.jiyu.community.domain.ContentVisibilityStatus;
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
