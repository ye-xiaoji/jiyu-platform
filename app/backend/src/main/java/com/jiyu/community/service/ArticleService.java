package com.jiyu.community.service;

import com.jiyu.media.service.MediaReferenceService;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.common.web.PageQuery;
import com.jiyu.common.web.PageResult;
import com.jiyu.common.web.PageResults;
import com.jiyu.community.enums.ArticleCategory;
import com.jiyu.community.enums.CommentTargetType;
import com.jiyu.community.enums.ContentVisibilityStatus;
import com.jiyu.community.entity.ArticleDO;
import com.jiyu.community.mapper.ArticleMapper;
import com.jiyu.community.mapper.CommentMapper;
import com.jiyu.community.dto.CommunityDtos;
import com.jiyu.interaction.service.InteractionService;
import com.jiyu.interaction.enums.FavoriteTargetType;
import com.jiyu.interaction.enums.LikeTargetType;
import java.util.Set;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 文章读写与级联删除；保留可见性、互动计数及原事务边界。 */
@Service
@RequiredArgsConstructor
public class ArticleService {
    private final ArticleMapper articleMapper;
    private final CommentMapper commentMapper;
    private final InteractionService interactionService;
    private final ContentAuthorResolver authorResolver;
    private final MediaReferenceService mediaReferenceService;

    /**
     * 分页读取文章，分类为空时读取全部文章。
     */
    @Transactional(readOnly = true)
    public PageResult<CommunityDtos.ArticleView> listArticles(PageQuery query, ArticleCategory category,
            Long currentUserId, Long authorId) {
        IPage<ArticleDO> page = articleMapper.selectPage(new Page<>(query.page(), query.size()),
                new LambdaQueryWrapper<ArticleDO>().eq(ArticleDO::getVisibilityStatus, ContentVisibilityStatus.VISIBLE)
                        .eq(category != null, ArticleDO::getCategory, category)
                        .eq(authorId != null, ArticleDO::getUserId, authorId).orderByDesc(ArticleDO::getCreatedAt));
        Set<Long> articleIds = page.getRecords().stream().map(ArticleDO::getId)
                .collect(java.util.stream.Collectors.toSet());
        Set<Long> likedIds = interactionService.likedIds(currentUserId, LikeTargetType.ARTICLE, articleIds);
        Set<Long> favoritedIds = interactionService.favoritedIds(currentUserId, FavoriteTargetType.ARTICLE, articleIds);
        Map<Long, CommunityDtos.AuthorView> authors = authorResolver.authors(page.getRecords().stream().map(ArticleDO::getUserId).toList());
        return PageResults.of(page, article -> toArticleView(article, currentUserId, likedIds.contains(article.getId()),
                                favoritedIds.contains(article.getId()), authors.get(article.getUserId())));
    }

    /**
     * 读取文章详情；不存在时统一按内容不存在处理。
     */
    @Transactional(readOnly = true)
    public CommunityDtos.ArticleDetailView articleDetail(Long id, Long currentUserId) {
        ArticleDO article = requireArticle(id);
        Set<Long> ids = Set.of(id);
        return toArticleDetail(article, currentUserId,
                interactionService.likedIds(currentUserId, LikeTargetType.ARTICLE, ids).contains(id),
                interactionService.favoritedIds(currentUserId, FavoriteTargetType.ARTICLE, ids).contains(id));
    }

    /**
     * 发布纯文本技术文章。
     */
    @Transactional
    public CommunityDtos.ArticleDetailView createArticle(Long userId, CommunityDtos.CreateArticleRequest request) {
        ArticleDO article = new ArticleDO();
        article.setUserId(userId);
        article.setCategory(request.category());
        article.setTitle(request.title());
        article.setCoverUrl(blankToNull(request.coverUrl()));
        article.setSummary(blankToNull(request.summary()));
        article.setContent(request.content());
        articleMapper.insert(article);
        mediaReferenceService.syncArticle(article.getId(), article.getCoverUrl(), article.getContent());
        return toArticleDetail(article, userId, false, false);
    }

    /**
     * 编辑文章只更新用户可编辑字段，并通过 user_id 条件保证本人隔离。
     */
    @Transactional
    public CommunityDtos.ArticleDetailView updateArticle(Long userId, Long id,
            CommunityDtos.CreateArticleRequest request) {
        int affected = articleMapper.updateCommunityArticle(id, userId, request.category(), request.title(),
                blankToNull(request.summary()), blankToNull(request.coverUrl()), request.content());
        if (affected == 0)
            throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
        mediaReferenceService.syncArticle(id, blankToNull(request.coverUrl()), request.content());
        return articleDetail(id, userId);
    }

    /**
     * 仅允许本人删除文章，并级联删除文章评论。
     */
    @Transactional
    public void deleteArticle(Long userId, Long id) {
        ArticleDO article = articleMapper.selectOne(new LambdaQueryWrapper<ArticleDO>().eq(ArticleDO::getId, id)
                .eq(ArticleDO::getUserId, userId).eq(ArticleDO::getVisibilityStatus, ContentVisibilityStatus.VISIBLE));
        if (article == null)
            throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
        deleteArticleCascade(id);
    }

    /**
     * 物理删除文章及其评论、互动关系；用户删除和管理员删除共用该事务级联助手。
     */
    @Transactional
    public void deleteArticleCascade(Long id) {
        if (articleMapper.selectById(id) == null)
            return;
        commentMapper.deleteByTarget(CommentTargetType.ARTICLE, id);
        interactionService.clearArticle(id);
        mediaReferenceService.clear("ARTICLE", id);
        articleMapper.deleteById(id);
    }

    private ArticleDO requireArticle(Long id) {
        ArticleDO article = articleMapper.selectOne(new LambdaQueryWrapper<ArticleDO>().eq(ArticleDO::getId, id)
                .eq(ArticleDO::getVisibilityStatus, ContentVisibilityStatus.VISIBLE));
        if (article == null)
            throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
        return article;
    }

    private CommunityDtos.ArticleView toArticleView(ArticleDO article, Long currentUserId, boolean isLiked,
            boolean isFavorited, CommunityDtos.AuthorView author) {
        return new CommunityDtos.ArticleView(article.getId(), article.getCategory(), article.getTitle(),
                article.getCoverUrl(), article.getSummary(), author, article.getCreatedAt(),
                isOwner(article.getUserId(), currentUserId), count(article.getLikeCount()),
                count(article.getFavoriteCount()), isLiked, isFavorited);
    }

    private CommunityDtos.ArticleDetailView toArticleDetail(ArticleDO article, Long currentUserId, boolean isLiked,
            boolean isFavorited) {
        return new CommunityDtos.ArticleDetailView(article.getId(), article.getCategory(), article.getTitle(),
                article.getCoverUrl(), article.getSummary(), article.getContent(), authorResolver.author(article.getUserId()),
                article.getCreatedAt(), isOwner(article.getUserId(), currentUserId), count(article.getLikeCount()),
                count(article.getFavoriteCount()), isLiked, isFavorited);
    }

    private boolean isOwner(Long authorId, Long currentUserId) {
        return currentUserId != null && authorId.equals(currentUserId);
    }

    private int count(Integer value) {
        return value == null ? 0 : value;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
