package com.jiyu.interaction.projection;

import com.jiyu.community.enums.CommentTargetType;
import com.jiyu.community.enums.ContentVisibilityStatus;
import java.time.Instant;

/**
 * 我的评论列表投影；目标通过 LEFT JOIN 保留已被物理删除的评论行。
 */
public record MeCommentPageRow(Long id, CommentTargetType targetType, Long targetId, String targetTitle,
        Boolean targetExists, ContentVisibilityStatus visibilityStatus, String content, Instant createdAt) {
}
