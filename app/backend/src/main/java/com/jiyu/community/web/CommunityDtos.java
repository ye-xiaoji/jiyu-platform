package com.jiyu.community.web;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.jiyu.community.domain.ArticleCategory;
import com.jiyu.community.domain.CommentTargetType;
import com.jiyu.community.domain.HelpStatus;
import com.jiyu.community.domain.PostType;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

/** 技术社区接口请求与响应 DTO。 */
public final class CommunityDtos {
  private CommunityDtos() {}

  public record AuthorView(Long id, String username, String nickname) {}

  public record CreatePostRequest(
      @NotNull PostType type,
      @NotBlank @Size(max = 500) String text,
      @Size(max = 9) List<@NotBlank @Size(max = 512) String> images,
      @Size(max = 512) String videoUrl) {
    @JsonIgnore
    @AssertTrue(message = "图片和视频不能同时使用")
    public boolean isMediaValid() {
      return images == null || images.isEmpty() || videoUrl == null || videoUrl.isBlank();
    }
  }

  public record UpdateHelpStatusRequest(@NotNull HelpStatus status) {}

  public record CreateArticleRequest(
      @NotNull ArticleCategory category,
      @NotBlank @Size(max = 64) String title,
      @Size(max = 200) String summary,
      @Size(max = 512) String coverUrl,
      @NotBlank @Size(max = 20000, message = "正文过长") String content) {}

  public record CreateCommentRequest(
      @NotNull CommentTargetType targetType,
      @NotNull @Positive Long targetId,
      @Positive Long parentId,
      @NotBlank @Size(max = 500) String content) {}

  public record PostView(
      Long id,
      PostType type,
      HelpStatus helpStatus,
      String text,
      List<String> images,
      String videoUrl,
      AuthorView author,
      Instant createdAt,
      boolean isOwner,
      int likeCount,
      int favoriteCount,
      boolean isLiked,
      boolean isFavorited) {}

  public record PostDetailView(
      Long id,
      PostType type,
      HelpStatus helpStatus,
      String text,
      List<String> images,
      String videoUrl,
      AuthorView author,
      Instant createdAt,
      boolean isOwner,
      int likeCount,
      int favoriteCount,
      boolean isLiked,
      boolean isFavorited) {}

  public record ArticleView(
      Long id,
      ArticleCategory category,
      String title,
      String coverUrl,
      String summary,
      AuthorView author,
      Instant createdAt,
      boolean isOwner,
      int likeCount,
      int favoriteCount,
      boolean isLiked,
      boolean isFavorited) {}

  public record ArticleDetailView(
      Long id,
      ArticleCategory category,
      String title,
      String coverUrl,
      String summary,
      String content,
      AuthorView author,
      Instant createdAt,
      boolean isOwner,
      int likeCount,
      int favoriteCount,
      boolean isLiked,
      boolean isFavorited) {}

  public record CommentView(
      Long id,
      CommentTargetType targetType,
      Long targetId,
      Long parentId,
      String content,
      AuthorView author,
      Instant createdAt,
      boolean isOwner) {}
}
