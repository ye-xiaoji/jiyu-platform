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

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResult<MediaDtos.AdminView>> list(@Valid PageQuery query, MediaType type, Boolean orphan,
            String sort) {
        return ApiResponse.success(mediaService.listAdmin(query, type, orphan, sort));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> delete(Authentication authentication, @PathVariable Long id) {
        mediaService.delete(Long.valueOf(authentication.getName()), true, id);
        return ApiResponse.success(null);
    }

    @GetMapping("/orphans/preview")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<MediaDtos.CleanupResult> previewOrphans() {
        return ApiResponse.success(new MediaDtos.CleanupResult(mediaService.orphanCount()));
    }

    @PostMapping("/orphans/cleanup")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<MediaDtos.CleanupResult> cleanupOrphans() {
        return ApiResponse.success(new MediaDtos.CleanupResult(mediaService.cleanupOrphans()));
    }
}
