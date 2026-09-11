package com.jiyu.community.web;

import com.jiyu.community.domain.ArticleCategory;
import com.jiyu.community.domain.CommentTargetType;
import com.jiyu.community.domain.ContentVisibilityStatus;
import com.jiyu.community.domain.PostType;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** 管理后台内容列表与状态操作 DTO；不复用用户端 DTO，避免把隐藏状态泄漏到用户端契约。 */
public final class AdminContentDtos {
  private AdminContentDtos() {}

  public record VisibilityRequest(@NotNull Boolean hidden) {}

  public record PostView(
      Long id,
      PostType type,
      String text,
      CommunityDtos.AuthorView author,
      Instant createdAt,
      ContentVisibilityStatus visibilityStatus,
      int likeCount,
      int favoriteCount) {}

  public record ArticleView(
      Long id,
      ArticleCategory category,
      String title,
      String summary,
      CommunityDtos.AuthorView author,
      Instant createdAt,
      ContentVisibilityStatus visibilityStatus,
      int likeCount,
      int favoriteCount) {}

  public record CommentView(
      Long id,
      CommentTargetType targetType,
      Long targetId,
      Long parentId,
      String content,
      CommunityDtos.AuthorView author,
      Instant createdAt,
      ContentVisibilityStatus visibilityStatus) {}
}
