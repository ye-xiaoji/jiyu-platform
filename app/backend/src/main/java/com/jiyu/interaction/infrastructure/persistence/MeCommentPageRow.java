package com.jiyu.interaction.infrastructure.persistence;

import com.jiyu.community.domain.CommentTargetType;
import com.jiyu.community.domain.ContentVisibilityStatus;
import java.time.Instant;

/** 我的评论列表投影；目标通过 LEFT JOIN 保留已被物理删除的评论行。 */
public record MeCommentPageRow(
    Long id,
    CommentTargetType targetType,
    Long targetId,
    String targetTitle,
    Boolean targetExists,
    ContentVisibilityStatus visibilityStatus,
    String content,
    Instant createdAt) {}
