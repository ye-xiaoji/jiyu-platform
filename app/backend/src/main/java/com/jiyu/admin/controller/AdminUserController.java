package com.jiyu.admin.controller;

import com.jiyu.admin.dto.AdminUserDtos;

import com.jiyu.admin.service.AdminUserService;
import com.jiyu.common.web.ApiResponse;
import com.jiyu.common.web.PageQuery;
import com.jiyu.common.web.PageResult;
import com.jiyu.user.enums.UserStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端用户接口；不提供物理删除入口。
 */
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
@Validated
public class AdminUserController {
    private final AdminUserService adminUserService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResult<AdminUserDtos.View>> list(@Valid @ModelAttribute PageQuery query,
            @RequestParam(required = false) UserStatus status, @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "created_desc") @Pattern(regexp = "created_desc|created_asc|username_asc|email_asc|status") String sort) {
        return ApiResponse.success(adminUserService.list(query, status, keyword, sort));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AdminUserDtos.View> updateStatus(Authentication authentication, @PathVariable Long id,
            @Valid @RequestBody AdminUserDtos.StatusRequest request) {
        return ApiResponse
                .success(adminUserService.updateStatus(Long.valueOf(authentication.getName()), id, request.status()));
    }
}
