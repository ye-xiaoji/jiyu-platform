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

    /**
     * 管理端分页查询动态。
     * <p>
     * 与用户端不同，这里包含已隐藏内容并回传可见状态；status 为空表示不过滤，结果按创建时间倒序。
     *
     * @param query  分页参数。
     * @param status 可选可见状态筛选：VISIBLE 或 HIDDEN。
     * @return 动态分页，含作者与互动计数。
     */
    @GetMapping("/posts")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResult<AdminContentDtos.PostView>> listPosts(@Valid @ModelAttribute PageQuery query,
            @RequestParam(required = false) ContentVisibilityStatus status) {
        return ApiResponse.success(adminContentService.listPosts(query, status));
    }

    /**
     * 管理端分页查询文章。
     * <p>
     * 包含已隐藏内容并回传可见状态；status 为空表示不过滤，结果按创建时间倒序。
     *
     * @param query  分页参数。
     * @param status 可选可见状态筛选。
     * @return 文章分页，含作者与互动计数。
     */
    @GetMapping("/articles")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResult<AdminContentDtos.ArticleView>> listArticles(@Valid @ModelAttribute PageQuery query,
            @RequestParam(required = false) ContentVisibilityStatus status) {
        return ApiResponse.success(adminContentService.listArticles(query, status));
    }

    /**
     * 管理端分页查询评论。
     * <p>
     * 包含已隐藏评论并回传可见状态；status 为空表示不过滤，结果按创建时间倒序。
     *
     * @param query  分页参数。
     * @param status 可选可见状态筛选。
     * @return 评论分页，含目标信息与作者。
     */
    @GetMapping("/comments")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResult<AdminContentDtos.CommentView>> listComments(@Valid @ModelAttribute PageQuery query,
            @RequestParam(required = false) ContentVisibilityStatus status) {
        return ApiResponse.success(adminContentService.listComments(query, status));
    }

    /**
     * 隐藏或恢复动态。
     * <p>
     * hidden=true 置为 HIDDEN，此后用户端列表不返回、详情按 CONTENT_NOT_FOUND 处理；hidden=false 恢复为
     * VISIBLE。状态切换可逆，不做物理删除；动态不存在返回 CONTENT_NOT_FOUND。
     *
     * @param id      动态 ID。
     * @param request hidden 为目标隐藏状态。
     * @return 更新后的动态视图，含可见状态。
     */
    @PatchMapping("/posts/{id}/visibility")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AdminContentDtos.PostView> setPostVisibility(@PathVariable Long id,
            @Valid @RequestBody AdminContentDtos.VisibilityRequest request) {
        return ApiResponse.success(adminContentService.setPostVisibility(id, request.hidden()));
    }

    /**
     * 隐藏或恢复文章。
     * <p>
     * 同动态语义：HIDDEN 后用户端不可读，恢复即回到 VISIBLE；文章不存在返回 CONTENT_NOT_FOUND。
     *
     * @param id      文章 ID。
     * @param request hidden 为目标隐藏状态。
     * @return 更新后的文章视图，含可见状态。
     */
    @PatchMapping("/articles/{id}/visibility")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AdminContentDtos.ArticleView> setArticleVisibility(@PathVariable Long id,
            @Valid @RequestBody AdminContentDtos.VisibilityRequest request) {
        return ApiResponse.success(adminContentService.setArticleVisibility(id, request.hidden()));
    }

    /**
     * 隐藏或恢复评论。
     * <p>
     * 隐藏只影响该条评论的可见性，不连带处理其子回复；评论不存在返回 CONTENT_NOT_FOUND。
     *
     * @param id      评论 ID。
     * @param request hidden 为目标隐藏状态。
     * @return 更新后的评论视图，含可见状态。
     */
    @PatchMapping("/comments/{id}/visibility")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AdminContentDtos.CommentView> setCommentVisibility(@PathVariable Long id,
            @Valid @RequestBody AdminContentDtos.VisibilityRequest request) {
        return ApiResponse.success(adminContentService.setCommentVisibility(id, request.hidden()));
    }

    /**
     * 物理删除动态。
     * <p>
     * 级联删除其评论与互动关系，不可恢复；重复删除视为成功以保证管理员动作幂等。
     *
     * @param id 动态 ID。
     * @return 统一响应信封，成功时 data 为 null。
     */
    @DeleteMapping("/posts/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> deletePost(@PathVariable Long id) {
        adminContentService.deletePost(id);
        return ApiResponse.success(null);
    }

    /**
     * 物理删除文章。
     * <p>
     * 级联删除其评论与互动关系，不可恢复；重复删除视为成功。
     *
     * @param id 文章 ID。
     * @return 统一响应信封，成功时 data 为 null。
     */
    @DeleteMapping("/articles/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> deleteArticle(@PathVariable Long id) {
        adminContentService.deleteArticle(id);
        return ApiResponse.success(null);
    }

    /**
     * 物理删除评论。
     * <p>
     * 连带删除其直接子回复，不可恢复；重复删除视为成功。
     *
     * @param id 评论 ID。
     * @return 统一响应信封，成功时 data 为 null。
     */
    @DeleteMapping("/comments/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> deleteComment(@PathVariable Long id) {
        adminContentService.deleteComment(id);
        return ApiResponse.success(null);
    }
}
