package com.jiyu.media.controller;
import com.jiyu.media.dto.MediaDtos;

import com.jiyu.common.web.ApiResponse;
import com.jiyu.common.web.PageQuery;
import com.jiyu.common.web.PageResult;
import com.jiyu.media.service.MediaService;
import com.jiyu.media.enums.MediaType;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端媒体列表与孤立清理。
 */
@RestController
@RequestMapping("/api/admin/media")
@RequiredArgsConstructor
public class AdminMediaController {
    private final MediaService mediaService;

    /**
     * 管理端分页查询媒体。
     * <p>
     * 只返回未删除的媒体，可按类型与是否孤立过滤；每条附带所有者、引用数量与被引用位置
     * （动态、文章、头像），便于判断能否清理。sort 传 created_asc 为升序，其余按创建时间倒序。
     *
     * @param query  分页参数。
     * @param type   可选媒体类型：IMAGE 或 VIDEO。
     * @param orphan 可选孤立筛选：true 只看无引用，false 只看有引用，空为全部。
     * @param sort   排序，created_asc 为升序。
     * @return 媒体分页。
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResult<MediaDtos.AdminView>> list(@Valid PageQuery query, MediaType type, Boolean orphan,
            String sort) {
        return ApiResponse.success(mediaService.listAdmin(query, type, orphan, sort));
    }

    /**
     * 管理员删除媒体。
     * <p>
     * 与用户端共用同一删除逻辑但跳过归属校验；仍被内容引用时返回 MEDIA_IN_USE，需先解除引用。
     *
     * @param authentication 当前管理员身份。
     * @param id             媒体 ID。
     * @return 统一响应信封，成功时 data 为 null。
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> delete(Authentication authentication, @PathVariable Long id) {
        mediaService.delete(Long.valueOf(authentication.getName()), true, id);
        return ApiResponse.success(null);
    }

    /**
     * 预览孤立媒体数量。
     * <p>
     * 这里统计所有无引用媒体；真正的清理还会额外要求创建时间超过宽限期（默认 24 小时），
     * 因此预览值可能大于实际可清理量，属于预期差异而非漏算。
     *
     * @return 清理结果，count 为无引用媒体总数。
     */
    @GetMapping("/orphans/preview")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<MediaDtos.CleanupResult> previewOrphans() {
        return ApiResponse.success(new MediaDtos.CleanupResult(mediaService.orphanCount()));
    }

    /**
     * 清理孤立媒体。
     * <p>
     * 只处理创建时间超过宽限期且没有任何引用的媒体：逐个在独立事务中重新判定引用后软删，
     * 提交成功才删除存储对象，避免快照之后新增的引用被误删。多个实例并发执行时由条件更新
     * 保证同一媒体只被清理一次；对象删除失败只记录告警，不回滚已提交的软删。
     *
     * @return 本次实际清理的条数。
     */
    @PostMapping("/orphans/cleanup")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<MediaDtos.CleanupResult> cleanupOrphans() {
        return ApiResponse.success(new MediaDtos.CleanupResult(mediaService.cleanupOrphans()));
    }
}
