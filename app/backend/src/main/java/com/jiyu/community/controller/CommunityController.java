package com.jiyu.community.controller;
import com.jiyu.community.dto.CommunityDtos;

import com.jiyu.common.web.ApiResponse;
import com.jiyu.common.web.PageQuery;
import com.jiyu.common.web.PageResult;
import com.jiyu.community.service.PostService;
import com.jiyu.community.service.ArticleService;
import com.jiyu.community.service.CommentService;
import com.jiyu.community.enums.ArticleCategory;
import com.jiyu.community.enums.CommentTargetType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 技术社区动态、文章和统一评论接口。
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CommunityController {
    private final PostService postService;
    private final ArticleService articleService;
    private final CommentService commentService;

    /**
     * 公开分页读取动态；登录用户额外获得本人标记。
     */
    @GetMapping("/posts")
    public ApiResponse<PageResult<CommunityDtos.PostView>> listPosts(@Valid @ModelAttribute PageQuery query,
            @RequestParam(required = false) Long authorId,
            @RequestParam(defaultValue = "latest") @Pattern(regexp = "latest|hot|recommended", message = "排序参数不正确") String sort,
            Authentication authentication) {
        return ApiResponse.success(postService.listPosts(query, optionalUserId(authentication), authorId, sort));
    }

    /**
     * 公开读取动态详情。
     */
    @GetMapping("/posts/{id}")
    public ApiResponse<CommunityDtos.PostDetailView> postDetail(@PathVariable Long id, Authentication authentication) {
        return ApiResponse.success(postService.postDetail(id, optionalUserId(authentication)));
    }

    /**
     * 登录用户发布动态。
     */
    @PostMapping("/posts")
    public ApiResponse<CommunityDtos.PostDetailView> createPost(Authentication authentication,
            @Valid @RequestBody CommunityDtos.CreatePostRequest request) {
        return ApiResponse.success(postService.createPost(userId(authentication), request));
    }

    /**
     * 仅允许本人编辑动态；计数、作者和创建时间由更新 SQL 明确排除。
     */
    @PutMapping("/posts/{id}")
    public ApiResponse<CommunityDtos.PostDetailView> updatePost(Authentication authentication, @PathVariable Long id,
            @Valid @RequestBody CommunityDtos.CreatePostRequest request) {
        return ApiResponse.success(postService.updatePost(userId(authentication), id, request));
    }

    /**
     * 仅本人删除动态，评论由应用事务级联清理。
     */
    @DeleteMapping("/posts/{id}")
    public ApiResponse<Void> deletePost(Authentication authentication, @PathVariable Long id) {
        postService.deletePost(userId(authentication), id);
        return ApiResponse.success(null);
    }

    /**
     * 作者标记或撤销技术求助的已解决状态；重复设置保持幂等。
     */
    @PatchMapping("/posts/{id}/help-status")
    public ApiResponse<CommunityDtos.PostDetailView> updateHelpStatus(Authentication authentication,
            @PathVariable Long id, @Valid @RequestBody CommunityDtos.UpdateHelpStatusRequest request) {
        return ApiResponse.success(postService.updateHelpStatus(userId(authentication), id, request.status()));
    }

    /**
     * 公开分页读取文章，可按分类筛选。
     */
    @GetMapping("/articles")
    public ApiResponse<PageResult<CommunityDtos.ArticleView>> listArticles(@Valid @ModelAttribute PageQuery query,
            @RequestParam(required = false) ArticleCategory category, @RequestParam(required = false) Long authorId,
            Authentication authentication) {
        return ApiResponse
                .success(articleService.listArticles(query, category, optionalUserId(authentication), authorId));
    }

    /**
     * 公开读取文章详情。
     */
    @GetMapping("/articles/{id}")
    public ApiResponse<CommunityDtos.ArticleDetailView> articleDetail(@PathVariable Long id,
            Authentication authentication) {
        return ApiResponse.success(articleService.articleDetail(id, optionalUserId(authentication)));
    }

    /**
     * 登录用户发布技术文章。
     */
    @PostMapping("/articles")
    public ApiResponse<CommunityDtos.ArticleDetailView> createArticle(Authentication authentication,
            @Valid @RequestBody CommunityDtos.CreateArticleRequest request) {
        return ApiResponse.success(articleService.createArticle(userId(authentication), request));
    }

    /**
     * 仅允许本人编辑文章；计数、作者和创建时间由更新 SQL 明确排除。
     */
    @PutMapping("/articles/{id}")
    public ApiResponse<CommunityDtos.ArticleDetailView> updateArticle(Authentication authentication,
            @PathVariable Long id, @Valid @RequestBody CommunityDtos.CreateArticleRequest request) {
        return ApiResponse.success(articleService.updateArticle(userId(authentication), id, request));
    }

    /**
     * 仅本人删除文章，评论由应用事务级联清理。
     */
    @DeleteMapping("/articles/{id}")
    public ApiResponse<Void> deleteArticle(Authentication authentication, @PathVariable Long id) {
        articleService.deleteArticle(userId(authentication), id);
        return ApiResponse.success(null);
    }

    /**
     * 公开读取动态或文章的统一评论。
     */
    @GetMapping("/comments")
    public ApiResponse<PageResult<CommunityDtos.CommentView>> listComments(@Valid @ModelAttribute PageQuery query,
            @RequestParam CommentTargetType targetType, @RequestParam Long targetId, Authentication authentication) {
        return ApiResponse
                .success(commentService.listComments(query, targetType, targetId, optionalUserId(authentication)));
    }

    /**
     * 登录用户发表评论或一级回复。
     */
    @PostMapping("/comments")
    public ApiResponse<CommunityDtos.CommentView> createComment(Authentication authentication,
            @Valid @RequestBody CommunityDtos.CreateCommentRequest request) {
        return ApiResponse.success(commentService.createComment(userId(authentication), request));
    }

    /**
     * 仅本人删除评论并连带删除直接子回复。
     */
    @DeleteMapping("/comments/{id}")
    public ApiResponse<Void> deleteComment(Authentication authentication, @PathVariable Long id) {
        commentService.deleteComment(userId(authentication), id);
        return ApiResponse.success(null);
    }

    private Long userId(Authentication authentication) {
        return Long.valueOf(authentication.getName());
    }

    private Long optionalUserId(Authentication authentication) {
        return authentication == null ? null : userId(authentication);
    }
}
