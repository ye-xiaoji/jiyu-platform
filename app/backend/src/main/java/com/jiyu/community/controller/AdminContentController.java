package com.jiyu.community.controller;
import com.jiyu.community.dto.AdminContentDtos;

import com.jiyu.common.web.ApiResponse;
import com.jiyu.common.web.PageQuery;
import com.jiyu.common.web.PageResult;
import com.jiyu.community.service.AdminContentService;
import com.jiyu.community.enums.ContentVisibilityStatus;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理员内容管理接口；每个端点显式声明 ADMIN 权限，用户端权限不作为安全边界。
 */
@RestController
@RequestMapping("/api/admin/content")
@RequiredArgsConstructor
public class AdminContentController {
    private final AdminContentService adminContentService;

    @GetMapping("/posts")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResult<AdminContentDtos.PostView>> listPosts(@Valid @ModelAttribute PageQuery query,
            @RequestParam(required = false) ContentVisibilityStatus status) {
        return ApiResponse.success(adminContentService.listPosts(query, status));
    }

    @GetMapping("/articles")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResult<AdminContentDtos.ArticleView>> listArticles(@Valid @ModelAttribute PageQuery query,
            @RequestParam(required = false) ContentVisibilityStatus status) {
        return ApiResponse.success(adminContentService.listArticles(query, status));
    }

    @GetMapping("/comments")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResult<AdminContentDtos.CommentView>> listComments(@Valid @ModelAttribute PageQuery query,
            @RequestParam(required = false) ContentVisibilityStatus status) {
        return ApiResponse.success(adminContentService.listComments(query, status));
    }

    @PatchMapping("/posts/{id}/visibility")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AdminContentDtos.PostView> setPostVisibility(@PathVariable Long id,
            @Valid @RequestBody AdminContentDtos.VisibilityRequest request) {
        return ApiResponse.success(adminContentService.setPostVisibility(id, request.hidden()));
    }

    @PatchMapping("/articles/{id}/visibility")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AdminContentDtos.ArticleView> setArticleVisibility(@PathVariable Long id,
            @Valid @RequestBody AdminContentDtos.VisibilityRequest request) {
        return ApiResponse.success(adminContentService.setArticleVisibility(id, request.hidden()));
    }

    @PatchMapping("/comments/{id}/visibility")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AdminContentDtos.CommentView> setCommentVisibility(@PathVariable Long id,
            @Valid @RequestBody AdminContentDtos.VisibilityRequest request) {
        return ApiResponse.success(adminContentService.setCommentVisibility(id, request.hidden()));
    }

    @DeleteMapping("/posts/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> deletePost(@PathVariable Long id) {
        adminContentService.deletePost(id);
        return ApiResponse.success(null);
    }

    @DeleteMapping("/articles/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> deleteArticle(@PathVariable Long id) {
        adminContentService.deleteArticle(id);
        return ApiResponse.success(null);
    }

    @DeleteMapping("/comments/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> deleteComment(@PathVariable Long id) {
        adminContentService.deleteComment(id);
        return ApiResponse.success(null);
    }
}
