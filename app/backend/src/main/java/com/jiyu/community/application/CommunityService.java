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
import com.jiyu.community.infrastructure.persistence.ArticleDO;
import com.jiyu.community.infrastructure.persistence.ArticleMapper;
import com.jiyu.community.infrastructure.persistence.CommentDO;
import com.jiyu.community.infrastructure.persistence.CommentMapper;
import com.jiyu.community.infrastructure.persistence.PostDO;
import com.jiyu.community.infrastructure.persistence.PostMapper;
import com.jiyu.community.web.CommunityDtos;
import com.jiyu.user.infrastructure.persistence.UserDO;
import com.jiyu.user.infrastructure.persistence.UserMapper;
import java.util.List;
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

  /** 分页读取动态，按创建时间倒序；匿名访问时 isOwner 恒为 false。 */
  @Transactional(readOnly = true)
  public PageResult<CommunityDtos.PostView> listPosts(PageQuery query, Long currentUserId) {
    IPage<PostDO> page =
        postMapper.selectPage(
            new Page<>(query.page(), query.size()),
            new LambdaQueryWrapper<PostDO>().orderByDesc(PostDO::getCreatedAt));
    return new PageResult<>(
        page.getRecords().stream().map(post -> toPostView(post, currentUserId)).toList(),
        page.getCurrent(),
        page.getSize(),
        page.getTotal());
  }

  /** 读取动态详情；不存在时统一按内容不存在处理。 */
  @Transactional(readOnly = true)
  public CommunityDtos.PostDetailView postDetail(Long id, Long currentUserId) {
    return toPostDetail(requirePost(id), currentUserId);
  }

  /** 发布动态并校验图片和视频的互斥规则。 */
  @Transactional
  public CommunityDtos.PostDetailView createPost(
      Long userId, CommunityDtos.CreatePostRequest request) {
    List<String> images = request.images() == null ? List.of() : request.images();
    String videoUrl = blankToNull(request.videoUrl());
    if (!images.isEmpty() && videoUrl != null) {
      throw new RequestValidationException("图片和视频不能同时使用");
    }
    PostDO post = new PostDO();
    post.setUserId(userId);
    post.setType(request.type());
    post.setText(request.text());
    post.setImages(writeImages(images));
    post.setVideoUrl(videoUrl);
    postMapper.insertCommunityPost(post);
    return toPostDetail(post, userId);
  }

  /** 仅允许本人删除动态，并在同一事务中删除其全部评论。 */
  @Transactional
  public void deletePost(Long userId, Long id) {
    PostDO post =
        postMapper.selectOne(
            new LambdaQueryWrapper<PostDO>().eq(PostDO::getId, id).eq(PostDO::getUserId, userId));
    if (post == null) throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
    commentMapper.deleteByTarget(CommentTargetType.POST, id);
    postMapper.deleteById(id);
  }

  /** 分页读取文章，分类为空时读取全部文章。 */
  @Transactional(readOnly = true)
  public PageResult<CommunityDtos.ArticleView> listArticles(
      PageQuery query, ArticleCategory category, Long currentUserId) {
    IPage<ArticleDO> page =
        articleMapper.selectPage(
            new Page<>(query.page(), query.size()),
            new LambdaQueryWrapper<ArticleDO>()
                .eq(category != null, ArticleDO::getCategory, category)
                .orderByDesc(ArticleDO::getCreatedAt));
    return new PageResult<>(
        page.getRecords().stream().map(article -> toArticleView(article, currentUserId)).toList(),
        page.getCurrent(),
        page.getSize(),
        page.getTotal());
  }

  /** 读取文章详情；不存在时统一按内容不存在处理。 */
  @Transactional(readOnly = true)
  public CommunityDtos.ArticleDetailView articleDetail(Long id, Long currentUserId) {
    return toArticleDetail(requireArticle(id), currentUserId);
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
    return toArticleDetail(article, userId);
  }

  /** 仅允许本人删除文章，并级联删除文章评论。 */
  @Transactional
  public void deleteArticle(Long userId, Long id) {
    ArticleDO article =
        articleMapper.selectOne(
            new LambdaQueryWrapper<ArticleDO>()
                .eq(ArticleDO::getId, id)
                .eq(ArticleDO::getUserId, userId));
    if (article == null) throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
    commentMapper.deleteByTarget(CommentTargetType.ARTICLE, id);
    articleMapper.deleteById(id);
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
      if (parent == null
          || parent.getTargetType() != request.targetType()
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
    commentMapper.delete(
        new LambdaQueryWrapper<CommentDO>().eq(CommentDO::getParentId, comment.getId()));
    commentMapper.deleteById(id);
  }

  private PostDO requirePost(Long id) {
    PostDO post = postMapper.selectById(id);
    if (post == null) throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
    return post;
  }

  private ArticleDO requireArticle(Long id) {
    ArticleDO article = articleMapper.selectById(id);
    if (article == null) throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
    return article;
  }

  private void ensureTarget(CommentTargetType targetType, Long targetId) {
    boolean exists =
        targetType == CommentTargetType.POST
            ? postMapper.selectById(targetId) != null
            : articleMapper.selectById(targetId) != null;
    if (!exists) throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
  }

  private CommunityDtos.PostView toPostView(PostDO post, Long currentUserId) {
    return new CommunityDtos.PostView(
        post.getId(),
        post.getType(),
        post.getText(),
        readImages(post.getImages()),
        post.getVideoUrl(),
        author(post.getUserId()),
        post.getCreatedAt(),
        isOwner(post.getUserId(), currentUserId));
  }

  private CommunityDtos.PostDetailView toPostDetail(PostDO post, Long currentUserId) {
    return new CommunityDtos.PostDetailView(
        post.getId(),
        post.getType(),
        post.getText(),
        readImages(post.getImages()),
        post.getVideoUrl(),
        author(post.getUserId()),
        post.getCreatedAt(),
        isOwner(post.getUserId(), currentUserId));
  }

  private CommunityDtos.ArticleView toArticleView(ArticleDO article, Long currentUserId) {
    return new CommunityDtos.ArticleView(
        article.getId(),
        article.getCategory(),
        article.getTitle(),
        article.getCoverUrl(),
        article.getSummary(),
        author(article.getUserId()),
        article.getCreatedAt(),
        isOwner(article.getUserId(), currentUserId));
  }

  private CommunityDtos.ArticleDetailView toArticleDetail(ArticleDO article, Long currentUserId) {
    return new CommunityDtos.ArticleDetailView(
        article.getId(),
        article.getCategory(),
        article.getTitle(),
        article.getCoverUrl(),
        article.getSummary(),
        article.getContent(),
        author(article.getUserId()),
        article.getCreatedAt(),
        isOwner(article.getUserId(), currentUserId));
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
