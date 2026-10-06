package com.jiyu.interaction.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.common.web.PageQuery;
import com.jiyu.common.web.PageResult;
import com.jiyu.community.domain.ContentVisibilityStatus;
import com.jiyu.community.infrastructure.persistence.ArticleDO;
import com.jiyu.community.infrastructure.persistence.ArticleMapper;
import com.jiyu.community.infrastructure.persistence.PostDO;
import com.jiyu.community.infrastructure.persistence.PostMapper;
import com.jiyu.interaction.domain.FavoriteTargetType;
import com.jiyu.interaction.domain.LikeTargetType;
import com.jiyu.interaction.infrastructure.persistence.ContentLikeDO;
import com.jiyu.interaction.infrastructure.persistence.ContentLikeMapper;
import com.jiyu.interaction.infrastructure.persistence.FavoriteDO;
import com.jiyu.interaction.infrastructure.persistence.FavoriteMapper;
import com.jiyu.interaction.web.InteractionDtos;
import com.jiyu.product.infrastructure.persistence.ProductMapper;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 互动关系用例；唯一约束负责防重，原子计数更新负责把关系变化和展示计数保持一致。 */
@Service
@RequiredArgsConstructor
public class InteractionService {
  private final ContentLikeMapper contentLikeMapper;
  private final FavoriteMapper favoriteMapper;
  private final PostMapper postMapper;
  private final ArticleMapper articleMapper;
  private final ProductMapper productMapper;

  /** 点赞接口采用状态切换；插入冲突不会重复增加计数，删除命中才会减少计数。 */
  @Transactional
  public InteractionDtos.LikeToggleView toggleLike(
      Long userId, LikeTargetType targetType, Long targetId) {
    contentLikeMapper.lockToggle(userId, targetType, targetId);
    ensureLikeTarget(targetType, targetId);
    int inserted = contentLikeMapper.insertIgnore(userId, targetType, targetId);
    boolean liked = inserted == 1;
    if (liked) {
      incrementLikeCount(targetType, targetId);
    } else if (contentLikeMapper.deleteByUserTarget(userId, targetType, targetId) == 1) {
      decrementLikeCount(targetType, targetId);
    }
    return new InteractionDtos.LikeToggleView(liked, likeCount(targetType, targetId));
  }

  /** 收藏接口采用状态切换；商品、动态和文章共用关系表但分别维护目标计数。 */
  @Transactional
  public InteractionDtos.FavoriteToggleView toggleFavorite(
      Long userId, FavoriteTargetType targetType, Long targetId) {
    // PRODUCT 与 POST/ARTICLE 的关系插入/删除及计数路径同构，均按同用户同目标加事务锁。
    favoriteMapper.lockToggle(userId, targetType, targetId);
    ensureFavoriteTarget(targetType, targetId);
    int inserted = favoriteMapper.insertIgnore(userId, targetType, targetId);
    boolean favorited = inserted == 1;
    if (favorited) {
      incrementFavoriteCount(targetType, targetId);
    } else if (favoriteMapper.deleteByUserTarget(userId, targetType, targetId) == 1) {
      decrementFavoriteCount(targetType, targetId);
    }
    return new InteractionDtos.FavoriteToggleView(favorited, favoriteCount(targetType, targetId));
  }

  @Transactional(readOnly = true)
  public Set<Long> likedIds(Long userId, LikeTargetType targetType, Collection<Long> targetIds) {
    if (userId == null || targetIds.isEmpty()) return Collections.emptySet();
    return contentLikeMapper
        .selectList(
            new LambdaQueryWrapper<ContentLikeDO>()
                .eq(ContentLikeDO::getUserId, userId)
                .eq(ContentLikeDO::getTargetType, targetType)
                .in(ContentLikeDO::getTargetId, targetIds))
        .stream()
        .map(ContentLikeDO::getTargetId)
        .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
  }

  @Transactional(readOnly = true)
  public Set<Long> favoritedIds(
      Long userId, FavoriteTargetType targetType, Collection<Long> targetIds) {
    if (userId == null || targetIds.isEmpty()) return Collections.emptySet();
    return favoriteMapper
        .selectList(
            new LambdaQueryWrapper<FavoriteDO>()
                .eq(FavoriteDO::getUserId, userId)
                .eq(FavoriteDO::getTargetType, targetType)
                .in(FavoriteDO::getTargetId, targetIds))
        .stream()
        .map(FavoriteDO::getTargetId)
        .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
  }

  /** 内容物理删除与关系清理共用上层事务，不再回写计数列。 */
  @Transactional
  public void clearPost(Long targetId) {
    contentLikeMapper.deleteByTargetRaw(LikeTargetType.POST.name(), targetId);
    favoriteMapper.deleteByTargetRaw(FavoriteTargetType.POST.name(), targetId);
  }

  @Transactional
  public void clearArticle(Long targetId) {
    contentLikeMapper.deleteByTargetRaw(LikeTargetType.ARTICLE.name(), targetId);
    favoriteMapper.deleteByTargetRaw(FavoriteTargetType.ARTICLE.name(), targetId);
  }

  @Transactional(readOnly = true)
  public PageResult<FavoriteDO> pageFavorites(
      Long userId, PageQuery query, FavoriteTargetType targetType) {
    LambdaQueryWrapper<FavoriteDO> wrapper =
        new LambdaQueryWrapper<FavoriteDO>()
            .eq(FavoriteDO::getUserId, userId)
            .eq(targetType != null, FavoriteDO::getTargetType, targetType)
            .orderByDesc(FavoriteDO::getCreatedAt)
            .orderByDesc(FavoriteDO::getId);
    applyVisibleFavoriteTargetFilter(wrapper);
    IPage<FavoriteDO> page =
        favoriteMapper.selectPage(new Page<>(query.page(), query.size()), wrapper);
    return new PageResult<>(page.getRecords(), page.getCurrent(), page.getSize(), page.getTotal());
  }

  @Transactional(readOnly = true)
  public long countFavorites(Long userId) {
    LambdaQueryWrapper<FavoriteDO> wrapper =
        new LambdaQueryWrapper<FavoriteDO>().eq(FavoriteDO::getUserId, userId);
    applyVisibleFavoriteTargetFilter(wrapper);
    return favoriteMapper.selectCount(wrapper);
  }

  @Transactional(readOnly = true)
  public long countLikesReceived(Long userId) {
    return contentLikeMapper.countReceivedByAuthor(userId);
  }

  private void applyVisibleFavoriteTargetFilter(LambdaQueryWrapper<FavoriteDO> wrapper) {
    wrapper.and(
        group ->
            group
                .eq(FavoriteDO::getTargetType, FavoriteTargetType.PRODUCT)
                .or(
                    post ->
                        post.eq(FavoriteDO::getTargetType, FavoriteTargetType.POST)
                            .inSql(
                                FavoriteDO::getTargetId,
                                "SELECT id FROM post WHERE visibility_status = 'VISIBLE'"))
                .or(
                    article ->
                        article
                            .eq(FavoriteDO::getTargetType, FavoriteTargetType.ARTICLE)
                            .inSql(
                                FavoriteDO::getTargetId,
                                "SELECT id FROM article WHERE visibility_status = 'VISIBLE'")));
  }

  private void ensureLikeTarget(LikeTargetType targetType, Long targetId) {
    boolean exists =
        targetType == LikeTargetType.POST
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

  private void ensureFavoriteTarget(FavoriteTargetType targetType, Long targetId) {
    boolean exists =
        switch (targetType) {
          case POST ->
              postMapper.selectOne(
                      new LambdaQueryWrapper<PostDO>()
                          .eq(PostDO::getId, targetId)
                          .eq(PostDO::getVisibilityStatus, ContentVisibilityStatus.VISIBLE))
                  != null;
          case ARTICLE ->
              articleMapper.selectOne(
                      new LambdaQueryWrapper<ArticleDO>()
                          .eq(ArticleDO::getId, targetId)
                          .eq(ArticleDO::getVisibilityStatus, ContentVisibilityStatus.VISIBLE))
                  != null;
          case PRODUCT -> productMapper.selectById(targetId) != null;
        };
    if (!exists) {
      throw new BizException(
          targetType == FavoriteTargetType.PRODUCT
              ? ErrorCode.PRODUCT_NOT_FOUND
              : ErrorCode.CONTENT_NOT_FOUND);
    }
  }

  private void incrementLikeCount(LikeTargetType targetType, Long targetId) {
    if (targetType == LikeTargetType.POST) postMapper.incrementLikeCount(targetId);
    else articleMapper.incrementLikeCount(targetId);
  }

  private void decrementLikeCount(LikeTargetType targetType, Long targetId) {
    if (targetType == LikeTargetType.POST) postMapper.decrementLikeCount(targetId);
    else articleMapper.decrementLikeCount(targetId);
  }

  private int likeCount(LikeTargetType targetType, Long targetId) {
    if (targetType == LikeTargetType.POST) return postMapper.selectById(targetId).getLikeCount();
    return articleMapper.selectById(targetId).getLikeCount();
  }

  private void incrementFavoriteCount(FavoriteTargetType targetType, Long targetId) {
    switch (targetType) {
      case POST -> postMapper.incrementFavoriteCount(targetId);
      case ARTICLE -> articleMapper.incrementFavoriteCount(targetId);
      case PRODUCT -> productMapper.incrementFavoriteCount(targetId);
    }
  }

  private void decrementFavoriteCount(FavoriteTargetType targetType, Long targetId) {
    switch (targetType) {
      case POST -> postMapper.decrementFavoriteCount(targetId);
      case ARTICLE -> articleMapper.decrementFavoriteCount(targetId);
      case PRODUCT -> productMapper.decrementFavoriteCount(targetId);
    }
  }

  private int favoriteCount(FavoriteTargetType targetType, Long targetId) {
    return switch (targetType) {
      case POST -> postMapper.selectById(targetId).getFavoriteCount();
      case ARTICLE -> articleMapper.selectById(targetId).getFavoriteCount();
      case PRODUCT -> productMapper.selectById(targetId).getFavoriteCount();
    };
  }
}
