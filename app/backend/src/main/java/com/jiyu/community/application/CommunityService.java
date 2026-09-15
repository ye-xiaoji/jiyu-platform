package com.jiyu.community.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.common.error.RequestValidationException;
import com.jiyu.common.web.PageQuery;
import com.jiyu.common.web.PageResult;
import com.jiyu.community.domain.ArticleCategory;
import com.jiyu.community.domain.CommentTargetType;
import com.jiyu.community.domain.ContentVisibilityStatus;
import com.jiyu.community.domain.HelpStatus;
import com.jiyu.community.domain.PostType;
import com.jiyu.community.infrastructure.persistence.ArticleDO;
import com.jiyu.community.infrastructure.persistence.ArticleMapper;
import com.jiyu.community.infrastructure.persistence.CommentDO;
import com.jiyu.community.infrastructure.persistence.CommentMapper;
import com.jiyu.community.infrastructure.persistence.PostDO;
import com.jiyu.community.infrastructure.persistence.PostMapper;
import com.jiyu.community.web.CommunityDtos;
import com.jiyu.interaction.application.InteractionService;
import com.jiyu.interaction.domain.FavoriteTargetType;
import com.jiyu.interaction.domain.LikeTargetType;
import com.jiyu.user.infrastructure.persistence.UserDO;
import com.jiyu.user.infrastructure.persistence.UserMapper;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 技术社区用例编排；负责公开浏览、内容发布、评论和本人级联删除。 */
@Service
@RequiredArgsConstructor
public class CommunityService {
  private final PostMapper postMapper;
  private final ArticleMapper articleMapper;
  private final CommentMapper commentMapper;
  private final UserMapper userMapper;
  private final ObjectMapper objectMapper;
  private final InteractionService interactionService;

  /** 分页读取动态并按白名单排序；匿名访问时 isOwner 恒为 false。 */
  @Transactional(readOnly = true)
  public PageResult<CommunityDtos.PostView> listPosts(
      PageQuery query, Long currentUserId, Long authorId, String sort) {
    IPage<PostDO> page =
        postMapper.selectPageBySort(new Page<>(query.page(), query.size()), authorId, sort);
    Set<Long> postIds =
        page.getRecords().stream().map(PostDO::getId).collect(java.util.stream.Collectors.toSet());
    Set<Long> likedIds = interactionService.likedIds(currentUserId, LikeTargetType.POST, postIds);
    Set<Long> favoritedIds =
        interactionService.favoritedIds(currentUserId, FavoriteTargetType.POST, postIds);
    return new PageResult<>(
        page.getRecords().stream()
            .map(
                post ->
                    toPostView(
                        post,
                        currentUserId,
                        likedIds.contains(post.getId()),
                        favoritedIds.contains(post.getId())))
            .toList(),
        page.getCurrent(),
        page.getSize(),
        page.getTotal());
  }

  /** 读取动态详情；不存在时统一按内容不存在处理。 */
  @Transactional(readOnly = true)
  public CommunityDtos.PostDetailView postDetail(Long id, Long currentUserId) {
    PostDO post = requirePost(id);
    Set<Long> ids = Set.of(id);
    return toPostDetail(
        post,
        currentUserId,
        interactionService.likedIds(currentUserId, LikeTargetType.POST, ids).contains(id),
        interactionService.favoritedIds(currentUserId, FavoriteTargetType.POST, ids).contains(id));
  }

  /** 发布动态并校验图片和视频的互斥规则。 */
  @Transactional
  public CommunityDtos.PostDetailView createPost(
      Long userId, CommunityDtos.CreatePostRequest request) {
    List<String> images = request.images() == null ? List.of() : request.images();
    String videoUrl = blankToNull(request.videoUrl());
    validatePostMedia(images, videoUrl);
    PostDO post = new PostDO();
    post.setUserId(userId);
    post.setType(request.type());
    post.setHelpStatus(request.type() == PostType.HELP ? HelpStatus.OPEN : null);
    post.setText(request.text());
    post.setImages(writeImages(images));
    post.setVideoUrl(videoUrl);
    postMapper.insertCommunityPost(post);
    return toPostDetail(post, userId, false, false);
  }

  /** 编辑动态只更新用户可编辑字段，并通过 user_id 条件保证本人隔离。 */
  @Transactional
  public CommunityDtos.PostDetailView updatePost(
      Long userId, Long id, CommunityDtos.CreatePostRequest request) {
    PostDO existing =
        postMapper.selectOne(
            new LambdaQueryWrapper<PostDO>()
                .eq(PostDO::getId, id)
                .eq(PostDO::getUserId, userId)
                .eq(PostDO::getVisibilityStatus, ContentVisibilityStatus.VISIBLE));
    if (existing == null) throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
    List<String> images = request.images() == null ? List.of() : request.images();
    String videoUrl = blankToNull(request.videoUrl());
    validatePostMedia(images, videoUrl);
    int affected =
        postMapper.updateCommunityPost(
            id,
            userId,
            request.type(),
            request.text(),
            writeImages(images),
            videoUrl,
            request.type() == PostType.HELP
                ? (existing.getHelpStatus() == null ? HelpStatus.OPEN : existing.getHelpStatus())
                : null);
    if (affected == 0) throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
    return postDetail(id, userId);
  }

  /** 仅作者可幂等切换技术求助状态；非 HELP 动态不接受状态写入。 */
  @Transactional
  public CommunityDtos.PostDetailView updateHelpStatus(
      Long userId, Long id, HelpStatus helpStatus) {
    PostDO post =
        postMapper.selectOne(
            new LambdaQueryWrapper<PostDO>()
                .eq(PostDO::getId, id)
                .eq(PostDO::getUserId, userId)
                .eq(PostDO::getVisibilityStatus, ContentVisibilityStatus.VISIBLE));
    if (post == null) throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
    if (post.getType() != PostType.HELP) {
      throw new RequestValidationException("只有技术求助动态可以设置求助状态");
    }
    postMapper.updateHelpStatus(id, userId, helpStatus);
    return postDetail(id, userId);
  }

  /** 仅允许本人删除动态，并在同一事务中删除其全部评论。 */
  @Transactional
  public void deletePost(Long userId, Long id) {
    PostDO post =
        postMapper.selectOne(
            new LambdaQueryWrapper<PostDO>()
                .eq(PostDO::getId, id)
                .eq(PostDO::getUserId, userId)
                .eq(PostDO::getVisibilityStatus, ContentVisibilityStatus.VISIBLE));
    if (post == null) throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
    deletePostCascade(id);
  }

  /** 分页读取文章，分类为空时读取全部文章。 */
  @Transactional(readOnly = true)
  public PageResult<CommunityDtos.ArticleView> listArticles(
      PageQuery query, ArticleCategory category, Long currentUserId, Long authorId) {
    IPage<ArticleDO> page =
        articleMapper.selectPage(
            new Page<>(query.page(), query.size()),
            new LambdaQueryWrapper<ArticleDO>()
                .eq(ArticleDO::getVisibilityStatus, ContentVisibilityStatus.VISIBLE)
                .eq(category != null, ArticleDO::getCategory, category)
                .eq(authorId != null, ArticleDO::getUserId, authorId)
                .orderByDesc(ArticleDO::getCreatedAt));
    Set<Long> articleIds =
        page.getRecords().stream()
            .map(ArticleDO::getId)
            .collect(java.util.stream.Collectors.toSet());
    Set<Long> likedIds =
        interactionService.likedIds(currentUserId, LikeTargetType.ARTICLE, articleIds);
    Set<Long> favoritedIds =
        interactionService.favoritedIds(currentUserId, FavoriteTargetType.ARTICLE, articleIds);
    return new PageResult<>(
        page.getRecords().stream()
            .map(
                article ->
                    toArticleView(
                        article,
                        currentUserId,
                        likedIds.contains(article.getId()),
                        favoritedIds.contains(article.getId())))
            .toList(),
        page.getCurrent(),
        page.getSize(),
        page.getTotal());
  }

  /** 读取文章详情；不存在时统一按内容不存在处理。 */
  @Transactional(readOnly = true)
  public CommunityDtos.ArticleDetailView articleDetail(Long id, Long currentUserId) {
    ArticleDO article = requireArticle(id);
    Set<Long> ids = Set.of(id);
    return toArticleDetail(
        article,
        currentUserId,
        interactionService.likedIds(currentUserId, LikeTargetType.ARTICLE, ids).contains(id),
        interactionService
            .favoritedIds(currentUserId, FavoriteTargetType.ARTICLE, ids)
            .contains(id));
  }

  /** 发布纯文本技术文章。 */
  @Transactional
  public CommunityDtos.ArticleDetailView createArticle(
      Long userId, CommunityDtos.CreateArticleRequest request) {
    ArticleDO article = new ArticleDO();
    article.setUserId(userId);
    article.setCategory(request.category());
    article.setTitle(request.title());
    article.setCoverUrl(blankToNull(request.coverUrl()));
    article.setSummary(blankToNull(request.summary()));
    article.setContent(request.content());
    articleMapper.insert(article);
    return toArticleDetail(article, userId, false, false);
  }

  /** 编辑文章只更新用户可编辑字段，并通过 user_id 条件保证本人隔离。 */
  @Transactional
  public CommunityDtos.ArticleDetailView updateArticle(
      Long userId, Long id, CommunityDtos.CreateArticleRequest request) {
    int affected =
        articleMapper.updateCommunityArticle(
            id,
            userId,
            request.category(),
            request.title(),
            blankToNull(request.summary()),
            blankToNull(request.coverUrl()),
            request.content());
    if (affected == 0) throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
    return articleDetail(id, userId);
  }

  /** 仅允许本人删除文章，并级联删除文章评论。 */
  @Transactional
  public void deleteArticle(Long userId, Long id) {
    ArticleDO article =
        articleMapper.selectOne(
            new LambdaQueryWrapper<ArticleDO>()
                .eq(ArticleDO::getId, id)
                .eq(ArticleDO::getUserId, userId)
                .eq(ArticleDO::getVisibilityStatus, ContentVisibilityStatus.VISIBLE));
    if (article == null) throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
    deleteArticleCascade(id);
  }

  /** 分页平铺读取一级评论和回复，按创建时间正序。 */
  @Transactional(readOnly = true)
  public PageResult<CommunityDtos.CommentView> listComments(
      PageQuery query, CommentTargetType targetType, Long targetId, Long currentUserId) {
    ensureTarget(targetType, targetId);
    IPage<CommentDO> page =
        commentMapper.selectPage(
            new Page<>(query.page(), query.size()),
            new LambdaQueryWrapper<CommentDO>()
                .eq(CommentDO::getTargetType, targetType)
                .eq(CommentDO::getTargetId, targetId)
                .eq(CommentDO::getVisibilityStatus, ContentVisibilityStatus.VISIBLE)
                .and(
                    wrapper ->
                        wrapper
                            .isNull(CommentDO::getParentId)
                            .or()
                            .notInSql(
                                CommentDO::getParentId,
                                "SELECT id FROM comment WHERE visibility_status = 'HIDDEN'"))
                .orderByAsc(CommentDO::getCreatedAt)
                .orderByAsc(CommentDO::getId));
    return new PageResult<>(
        page.getRecords().stream().map(comment -> toCommentView(comment, currentUserId)).toList(),
        page.getCurrent(),
        page.getSize(),
        page.getTotal());
  }

  /** 发布评论或一级回复；回复父评论必须属于同一目标且本身不是回复。 */
  @Transactional
  public CommunityDtos.CommentView createComment(
      Long userId, CommunityDtos.CreateCommentRequest request) {
    ensureTarget(request.targetType(), request.targetId());
    if (request.parentId() != null) {
      CommentDO parent = commentMapper.selectById(request.parentId());
      if (parent == null) {
        throw new RequestValidationException("回复必须指向同一目标的一级评论");
      }
      if (parent.getVisibilityStatus() != ContentVisibilityStatus.VISIBLE) {
        throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
      }
      if (parent.getTargetType() != request.targetType()
          || !parent.getTargetId().equals(request.targetId())
          || parent.getParentId() != null) {
        throw new RequestValidationException("回复必须指向同一目标的一级评论");
      }
    }
    CommentDO comment = new CommentDO();
    comment.setTargetType(request.targetType());
    comment.setTargetId(request.targetId());
    comment.setParentId(request.parentId());
    comment.setUserId(userId);
    comment.setContent(request.content());
    commentMapper.insert(comment);
    return toCommentView(comment, userId);
  }

  /** 仅允许本人删除评论，并连带删除其直接子回复。 */
  @Transactional
  public void deleteComment(Long userId, Long id) {
    CommentDO comment =
        commentMapper.selectOne(
            new LambdaQueryWrapper<CommentDO>()
                .eq(CommentDO::getId, id)
                .eq(CommentDO::getUserId, userId));
    if (comment == null) throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
    deleteCommentCascade(id);
  }

  /** 物理删除动态及其评论、互动关系；用户删除和管理员删除共用该事务级联助手。 */
  @Transactional
  public void deletePostCascade(Long id) {
    if (postMapper.selectById(id) == null) return;
    commentMapper.deleteByTarget(CommentTargetType.POST, id);
    interactionService.clearPost(id);
    postMapper.deleteById(id);
  }

  /** 物理删除文章及其评论、互动关系；用户删除和管理员删除共用该事务级联助手。 */
  @Transactional
  public void deleteArticleCascade(Long id) {
    if (articleMapper.selectById(id) == null) return;
    commentMapper.deleteByTarget(CommentTargetType.ARTICLE, id);
    interactionService.clearArticle(id);
    articleMapper.deleteById(id);
  }

  /** 物理删除评论及其直接子回复；重复删除视为成功，保证管理员动作幂等。 */
  @Transactional
  public void deleteCommentCascade(Long id) {
    if (commentMapper.selectById(id) == null) return;
    commentMapper.delete(new LambdaQueryWrapper<CommentDO>().eq(CommentDO::getParentId, id));
    commentMapper.deleteById(id);
  }

  private PostDO requirePost(Long id) {
    PostDO post =
        postMapper.selectOne(
            new LambdaQueryWrapper<PostDO>()
                .eq(PostDO::getId, id)
                .eq(PostDO::getVisibilityStatus, ContentVisibilityStatus.VISIBLE));
    if (post == null) throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
    return post;
  }

  private ArticleDO requireArticle(Long id) {
    ArticleDO article =
        articleMapper.selectOne(
            new LambdaQueryWrapper<ArticleDO>()
                .eq(ArticleDO::getId, id)
                .eq(ArticleDO::getVisibilityStatus, ContentVisibilityStatus.VISIBLE));
    if (article == null) throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
    return article;
  }

  private void ensureTarget(CommentTargetType targetType, Long targetId) {
    boolean exists =
        targetType == CommentTargetType.POST
            ? postMapper.selectOne(
                    new LambdaQueryWrapper<PostDO>()
                        .eq(PostDO::getId, targetId)
                        .eq(PostDO::getVisibilityStatus, ContentVisibilityStatus.VISIBLE))
                != null
            : articleMapper.selectOne(
                    new LambdaQueryWrapper<ArticleDO>()
                        .eq(ArticleDO::getId, targetId)
                        .eq(ArticleDO::getVisibilityStatus, ContentVisibilityStatus.VISIBLE))
                != null;
    if (!exists) throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
  }

  private void validatePostMedia(List<String> images, String videoUrl) {
    if (!images.isEmpty() && videoUrl != null) {
      throw new RequestValidationException("图片和视频不能同时使用");
    }
  }

  private CommunityDtos.PostView toPostView(
      PostDO post, Long currentUserId, boolean isLiked, boolean isFavorited) {
    return new CommunityDtos.PostView(
        post.getId(),
        post.getType(),
        post.getHelpStatus(),
        post.getText(),
        readImages(post.getImages()),
        post.getVideoUrl(),
        author(post.getUserId()),
        post.getCreatedAt(),
        isOwner(post.getUserId(), currentUserId),
        count(post.getLikeCount()),
        count(post.getFavoriteCount()),
        isLiked,
        isFavorited);
  }

  private CommunityDtos.PostDetailView toPostDetail(
      PostDO post, Long currentUserId, boolean isLiked, boolean isFavorited) {
    return new CommunityDtos.PostDetailView(
        post.getId(),
        post.getType(),
        post.getHelpStatus(),
        post.getText(),
        readImages(post.getImages()),
        post.getVideoUrl(),
        author(post.getUserId()),
        post.getCreatedAt(),
        isOwner(post.getUserId(), currentUserId),
        count(post.getLikeCount()),
        count(post.getFavoriteCount()),
        isLiked,
        isFavorited);
  }

  private CommunityDtos.ArticleView toArticleView(
      ArticleDO article, Long currentUserId, boolean isLiked, boolean isFavorited) {
    return new CommunityDtos.ArticleView(
        article.getId(),
        article.getCategory(),
        article.getTitle(),
        article.getCoverUrl(),
        article.getSummary(),
        author(article.getUserId()),
        article.getCreatedAt(),
        isOwner(article.getUserId(), currentUserId),
        count(article.getLikeCount()),
        count(article.getFavoriteCount()),
        isLiked,
        isFavorited);
  }

  private CommunityDtos.ArticleDetailView toArticleDetail(
      ArticleDO article, Long currentUserId, boolean isLiked, boolean isFavorited) {
    return new CommunityDtos.ArticleDetailView(
        article.getId(),
        article.getCategory(),
        article.getTitle(),
        article.getCoverUrl(),
        article.getSummary(),
        article.getContent(),
        author(article.getUserId()),
        article.getCreatedAt(),
        isOwner(article.getUserId(), currentUserId),
        count(article.getLikeCount()),
        count(article.getFavoriteCount()),
        isLiked,
        isFavorited);
  }

  private CommunityDtos.CommentView toCommentView(CommentDO comment, Long currentUserId) {
    return new CommunityDtos.CommentView(
        comment.getId(),
        comment.getTargetType(),
        comment.getTargetId(),
        comment.getParentId(),
        comment.getContent(),
        author(comment.getUserId()),
        comment.getCreatedAt(),
        isOwner(comment.getUserId(), currentUserId));
  }

  private CommunityDtos.AuthorView author(Long userId) {
    UserDO user = userMapper.selectById(userId);
    if (user == null) return new CommunityDtos.AuthorView(userId, "unknown", "未知用户");
    return new CommunityDtos.AuthorView(user.getId(), user.getUsername(), user.getNickname());
  }

  private boolean isOwner(Long authorId, Long currentUserId) {
    return currentUserId != null && authorId.equals(currentUserId);
  }

  private int count(Integer value) {
    return value == null ? 0 : value;
  }

  private String writeImages(List<String> images) {
    try {
      return objectMapper.writeValueAsString(images);
    } catch (Exception exception) {
      throw new BizException(ErrorCode.INTERNAL_ERROR);
    }
  }

  private List<String> readImages(String value) {
    try {
      JsonNode node = objectMapper.readTree(value == null ? "[]" : value);
      if (!(node instanceof ArrayNode)) return List.of();
      return objectMapper.convertValue(
          node, objectMapper.getTypeFactory().constructCollectionType(List.class, String.class));
    } catch (Exception exception) {
      return List.of();
    }
  }

  private String blankToNull(String value) {
    return value == null || value.isBlank() ? null : value;
  }
}
