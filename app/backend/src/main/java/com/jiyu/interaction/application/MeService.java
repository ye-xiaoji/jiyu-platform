package com.jiyu.interaction.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyu.auth.application.RefreshTokenStore;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.common.error.RequestValidationException;
import com.jiyu.common.web.PageQuery;
import com.jiyu.common.web.PageResult;
import com.jiyu.community.application.CommunityService;
import com.jiyu.community.domain.ArticleCategory;
import com.jiyu.community.domain.ContentVisibilityStatus;
import com.jiyu.community.infrastructure.persistence.ArticleDO;
import com.jiyu.community.infrastructure.persistence.ArticleMapper;
import com.jiyu.community.infrastructure.persistence.CommentMapper;
import com.jiyu.community.infrastructure.persistence.PostDO;
import com.jiyu.community.infrastructure.persistence.PostMapper;
import com.jiyu.interaction.domain.FavoriteTargetType;
import com.jiyu.interaction.infrastructure.persistence.FavoriteDO;
import com.jiyu.interaction.infrastructure.persistence.MeCommentPageRow;
import com.jiyu.interaction.web.MeDtos;
import com.jiyu.product.infrastructure.persistence.ProductDO;
import com.jiyu.product.infrastructure.persistence.ProductMapper;
import com.jiyu.user.domain.UserStatus;
import com.jiyu.user.infrastructure.persistence.UserDO;
import com.jiyu.user.infrastructure.persistence.UserMapper;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 个人中心用例；所有查询均以当前 access token 的 userId 为唯一归属边界。 */
@Service
@RequiredArgsConstructor
public class MeService {
  private final UserMapper userMapper;
  private final CommentMapper commentMapper;
  private final RefreshTokenStore refreshTokens;
  private final PasswordEncoder passwordEncoder;
  private final PostMapper postMapper;
  private final ArticleMapper articleMapper;
  private final ProductMapper productMapper;
  private final InteractionService interactionService;
  private final CommunityService communityService;

  @Transactional(readOnly = true)
  public MeDtos.ProfileView profile(Long userId) {
    return toProfile(requireUser(userId));
  }

  @Transactional
  public MeDtos.ProfileView updateProfile(Long userId, MeDtos.UpdateProfileRequest request) {
    UserDO user = requireUser(userId);
    ArticleCategory techDirection = parseTechDirection(request.techDirection(), user);
    userMapper.updateProfile(
        userId,
        request.nickname() == null ? user.getNickname() : request.nickname(),
        request.avatarUrl() == null ? user.getAvatarUrl() : request.avatarUrl(),
        request.bio() == null ? user.getBio() : request.bio(),
        techDirection);
    return toProfile(requireUser(userId));
  }

  /** 修改密码成功后吊销用户的全部刷新令牌，避免旧会话继续刷新出新访问令牌。 */
  @Transactional
  public void changePassword(Long userId, MeDtos.ChangePasswordRequest request) {
    UserDO user = requireUser(userId);
    if (!passwordEncoder.matches(request.oldPassword(), user.getPasswordHash())) {
      throw new BizException(ErrorCode.CREDENTIALS_INVALID, "旧密码不正确");
    }
    userMapper.updatePassword(userId, passwordEncoder.encode(request.newPassword()));
    refreshTokens.deleteAllForUser(userId);
  }

  /** 分页读取本人评论；目标被删除时保留评论并通过 targetExists 标记。 */
  @Transactional(readOnly = true)
  public PageResult<MeDtos.CommentView> comments(Long userId, PageQuery query, String sort) {
    IPage<MeCommentPageRow> page =
        commentMapper.selectMinePage(new Page<>(query.page(), query.size()), userId, sort);
    return new PageResult<>(
        page.getRecords().stream()
            .map(
                row ->
                    new MeDtos.CommentView(
                        row.id(),
                        row.targetType(),
                        row.targetId(),
                        row.targetTitle(),
                        Boolean.TRUE.equals(row.targetExists()),
                        row.visibilityStatus(),
                        row.content(),
                        row.createdAt()))
            .toList(),
        page.getCurrent(),
        page.getSize(),
        page.getTotal());
  }

  @Transactional(readOnly = true)
  public PageResult<com.jiyu.community.web.CommunityDtos.PostView> posts(
      Long userId, PageQuery query) {
    return communityService.listPosts(query, userId, userId, "latest");
  }

  @Transactional(readOnly = true)
  public PageResult<com.jiyu.community.web.CommunityDtos.ArticleView> articles(
      Long userId, PageQuery query, ArticleCategory category) {
    return communityService.listArticles(query, category, userId, userId);
  }

  @Transactional(readOnly = true)
  public PageResult<MeDtos.FavoriteItemView> favorites(
      Long userId, PageQuery query, FavoriteTargetType targetType) {
    PageResult<FavoriteDO> page = interactionService.pageFavorites(userId, query, targetType);
    Map<Long, PostDO> posts = new HashMap<>();
    Map<Long, ArticleDO> articles = new HashMap<>();
    Map<Long, ProductDO> products = new HashMap<>();
    Map<FavoriteTargetType, List<Long>> idsByType =
        page.items().stream()
            .collect(
                Collectors.groupingBy(
                    FavoriteDO::getTargetType,
                    Collectors.mapping(FavoriteDO::getTargetId, Collectors.toList())));
    List<Long> postIds = idsByType.getOrDefault(FavoriteTargetType.POST, List.of());
    if (!postIds.isEmpty()) {
      postMapper.selectBatchIds(postIds).forEach(post -> posts.put(post.getId(), post));
    }
    List<Long> articleIds = idsByType.getOrDefault(FavoriteTargetType.ARTICLE, List.of());
    if (!articleIds.isEmpty()) {
      articleMapper
          .selectBatchIds(articleIds)
          .forEach(article -> articles.put(article.getId(), article));
    }
    List<Long> productIds = idsByType.getOrDefault(FavoriteTargetType.PRODUCT, List.of());
    if (!productIds.isEmpty()) {
      productMapper
          .selectBatchIds(productIds)
          .forEach(product -> products.put(product.getId(), product));
    }
    List<MeDtos.FavoriteItemView> items =
        page.items().stream()
            .map(favorite -> toFavoriteView(favorite, posts, articles, products))
            .filter(java.util.Objects::nonNull)
            .toList();
    return new PageResult<>(items, page.page(), page.size(), page.total());
  }

  @Transactional(readOnly = true)
  public MeDtos.StatsView stats(Long userId) {
    requireUser(userId);
    long postCount =
        postMapper.selectCount(
            new LambdaQueryWrapper<PostDO>()
                .eq(PostDO::getUserId, userId)
                .eq(PostDO::getVisibilityStatus, ContentVisibilityStatus.VISIBLE));
    long articleCount =
        articleMapper.selectCount(
            new LambdaQueryWrapper<ArticleDO>()
                .eq(ArticleDO::getUserId, userId)
                .eq(ArticleDO::getVisibilityStatus, ContentVisibilityStatus.VISIBLE));
    return new MeDtos.StatsView(
        postCount,
        articleCount,
        interactionService.countFavorites(userId),
        interactionService.countLikesReceived(userId));
  }

  private UserDO requireUser(Long userId) {
    UserDO user = userMapper.selectById(userId);
    if (user == null || user.getStatus() == UserStatus.DELETED) {
      throw new BizException(ErrorCode.AUTH_REQUIRED);
    }
    if (user.getStatus() == UserStatus.DISABLED) {
      throw new BizException(ErrorCode.ACCOUNT_DISABLED);
    }
    return user;
  }

  /** 技术方向只接受文章分类枚举；空串表示清除，null 表示沿用未提交字段。 */
  private ArticleCategory parseTechDirection(String value, UserDO user) {
    if (value == null) return user.getTechDirection();
    if (value.isBlank()) return null;
    try {
      return ArticleCategory.valueOf(value);
    } catch (IllegalArgumentException exception) {
      throw new RequestValidationException("技术方向不在可选领域内");
    }
  }

  private MeDtos.ProfileView toProfile(UserDO user) {
    return new MeDtos.ProfileView(
        user.getId(),
        user.getUsername(),
        user.getNickname(),
        user.getAvatarUrl(),
        user.getBio(),
        user.getTechDirection(),
        user.getEmail(),
        user.getRole(),
        user.getStatus(),
        user.getCreatedAt());
  }

  private MeDtos.FavoriteItemView toFavoriteView(
      FavoriteDO favorite,
      Map<Long, PostDO> posts,
      Map<Long, ArticleDO> articles,
      Map<Long, ProductDO> products) {
    return switch (favorite.getTargetType()) {
      case POST -> {
        PostDO post = posts.get(favorite.getTargetId());
        yield post == null
            ? null
            : new MeDtos.FavoriteItemView(
                favorite.getId(),
                favorite.getTargetType(),
                favorite.getTargetId(),
                truncate(post.getText()),
                null,
                favorite.getCreatedAt());
      }
      case ARTICLE -> {
        ArticleDO article = articles.get(favorite.getTargetId());
        yield article == null
            ? null
            : new MeDtos.FavoriteItemView(
                favorite.getId(),
                favorite.getTargetType(),
                favorite.getTargetId(),
                article.getTitle(),
                article.getCoverUrl(),
                favorite.getCreatedAt());
      }
      case PRODUCT -> {
        ProductDO product = products.get(favorite.getTargetId());
        yield product == null
            ? null
            : new MeDtos.FavoriteItemView(
                favorite.getId(),
                favorite.getTargetType(),
                favorite.getTargetId(),
                product.getTitle(),
                product.getCoverUrl(),
                favorite.getCreatedAt());
      }
    };
  }

  private String truncate(String value) {
    return value.length() <= 50 ? value : value.substring(0, 50);
  }
}
