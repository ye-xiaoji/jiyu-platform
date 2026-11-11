package com.jiyu.community.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.common.web.PageQuery;
import com.jiyu.common.web.PageResult;
import com.jiyu.community.enums.ContentVisibilityStatus;
import com.jiyu.community.entity.ArticleDO;
import com.jiyu.community.mapper.ArticleMapper;
import com.jiyu.community.entity.CommentDO;
import com.jiyu.community.mapper.CommentMapper;
import com.jiyu.community.entity.PostDO;
import com.jiyu.community.mapper.PostMapper;
import com.jiyu.community.dto.AdminContentDtos;
import com.jiyu.community.dto.CommunityDtos;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 管理后台内容管理用例；隐藏只改可见状态，删除复用社区级联助手。
 */
@Service
@RequiredArgsConstructor
public class AdminContentService {
    private final PostMapper postMapper;
    private final ArticleMapper articleMapper;
    private final CommentMapper commentMapper;
    private final ContentAuthorResolver authorResolver;
    private final PostService postService;
    private final ArticleService articleService;
    private final CommentService commentService;

    @Transactional(readOnly = true)
    public PageResult<AdminContentDtos.PostView> listPosts(PageQuery query, ContentVisibilityStatus status) {
        IPage<PostDO> page = postMapper.selectPage(new Page<>(query.page(), query.size()),
                new LambdaQueryWrapper<PostDO>().eq(status != null, PostDO::getVisibilityStatus, status)
                        .orderByDesc(PostDO::getCreatedAt).orderByDesc(PostDO::getId));
        Map<Long, CommunityDtos.AuthorView> authors = authorResolver.authors(page.getRecords().stream().map(PostDO::getUserId).toList());
        return new PageResult<>(page.getRecords().stream().map(post -> toPostView(post, authors.get(post.getUserId()))).toList(), page.getCurrent(),
                page.getSize(), page.getTotal());
    }

    @Transactional(readOnly = true)
    public PageResult<AdminContentDtos.ArticleView> listArticles(PageQuery query, ContentVisibilityStatus status) {
        IPage<ArticleDO> page = articleMapper.selectPage(new Page<>(query.page(), query.size()),
                new LambdaQueryWrapper<ArticleDO>().eq(status != null, ArticleDO::getVisibilityStatus, status)
                        .orderByDesc(ArticleDO::getCreatedAt).orderByDesc(ArticleDO::getId));
        Map<Long, CommunityDtos.AuthorView> authors = authorResolver.authors(page.getRecords().stream().map(ArticleDO::getUserId).toList());
        return new PageResult<>(page.getRecords().stream().map(article -> toArticleView(article, authors.get(article.getUserId()))).toList(), page.getCurrent(),
                page.getSize(), page.getTotal());
    }

    @Transactional(readOnly = true)
    public PageResult<AdminContentDtos.CommentView> listComments(PageQuery query, ContentVisibilityStatus status) {
        IPage<CommentDO> page = commentMapper.selectPage(new Page<>(query.page(), query.size()),
                new LambdaQueryWrapper<CommentDO>().eq(status != null, CommentDO::getVisibilityStatus, status)
                        .orderByDesc(CommentDO::getCreatedAt).orderByDesc(CommentDO::getId));
        Map<Long, CommunityDtos.AuthorView> authors = authorResolver.authors(page.getRecords().stream().map(CommentDO::getUserId).toList());
        return new PageResult<>(page.getRecords().stream().map(comment -> toCommentView(comment, authors.get(comment.getUserId()))).toList(), page.getCurrent(),
                page.getSize(), page.getTotal());
    }

    @Transactional
    public AdminContentDtos.PostView setPostVisibility(Long id, boolean hidden) {
        requirePost(id);
        postMapper.updateVisibility(id, visibility(hidden));
        return toPostView(requirePost(id));
    }

    @Transactional
    public AdminContentDtos.ArticleView setArticleVisibility(Long id, boolean hidden) {
        requireArticle(id);
        articleMapper.updateVisibility(id, visibility(hidden));
        return toArticleView(requireArticle(id));
    }

    @Transactional
    public AdminContentDtos.CommentView setCommentVisibility(Long id, boolean hidden) {
        requireComment(id);
        commentMapper.updateVisibility(id, visibility(hidden));
        return toCommentView(requireComment(id));
    }

    @Transactional
    public void deletePost(Long id) {
        postService.deletePostCascade(id);
    }

    @Transactional
    public void deleteArticle(Long id) {
        articleService.deleteArticleCascade(id);
    }

    @Transactional
    public void deleteComment(Long id) {
        commentService.deleteCommentCascade(id);
    }

    private PostDO requirePost(Long id) {
        PostDO post = postMapper.selectById(id);
        if (post == null)
            throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
        return post;
    }

    private ArticleDO requireArticle(Long id) {
        ArticleDO article = articleMapper.selectById(id);
        if (article == null)
            throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
        return article;
    }

    private CommentDO requireComment(Long id) {
        CommentDO comment = commentMapper.selectById(id);
        if (comment == null)
            throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
        return comment;
    }

    private ContentVisibilityStatus visibility(boolean hidden) {
        return hidden ? ContentVisibilityStatus.HIDDEN : ContentVisibilityStatus.VISIBLE;
    }

    private AdminContentDtos.PostView toPostView(PostDO post) {
        return toPostView(post, authorResolver.author(post.getUserId()));
    }

    private AdminContentDtos.PostView toPostView(PostDO post, CommunityDtos.AuthorView author) {
        return new AdminContentDtos.PostView(post.getId(), post.getType(), post.getText(), author,
                post.getCreatedAt(), post.getVisibilityStatus(), count(post.getLikeCount()),
                count(post.getFavoriteCount()));
    }

    private AdminContentDtos.ArticleView toArticleView(ArticleDO article) {
        return toArticleView(article, authorResolver.author(article.getUserId()));
    }

    private AdminContentDtos.ArticleView toArticleView(ArticleDO article, CommunityDtos.AuthorView author) {
        return new AdminContentDtos.ArticleView(article.getId(), article.getCategory(), article.getTitle(),
                article.getSummary(), author, article.getCreatedAt(),
                article.getVisibilityStatus(), count(article.getLikeCount()), count(article.getFavoriteCount()));
    }

    private AdminContentDtos.CommentView toCommentView(CommentDO comment) {
        return toCommentView(comment, authorResolver.author(comment.getUserId()));
    }

    private AdminContentDtos.CommentView toCommentView(CommentDO comment, CommunityDtos.AuthorView author) {
        return new AdminContentDtos.CommentView(comment.getId(), comment.getTargetType(), comment.getTargetId(),
                comment.getParentId(), comment.getContent(), author, comment.getCreatedAt(),
                comment.getVisibilityStatus());
    }

    private int count(Integer value) {
        return value == null ? 0 : value;
    }
}
