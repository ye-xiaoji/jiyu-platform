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

    /**
     * 管理端分页查询用户。
     * <p>
     * keyword 对用户名、邮箱与昵称做不区分大小写的模糊匹配；sort 只接受白名单值，其他值参数校验
     * 失败。默认按注册时间倒序。
     *
     * @param query   分页参数。
     * @param status  可选账号状态筛选。
     * @param keyword 可选搜索词，匹配用户名、邮箱或昵称。
     * @param sort    排序：created_desc、created_asc、username_asc、email_asc 或 status。
     * @return 用户分页。
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResult<AdminUserDtos.View>> list(@Valid @ModelAttribute PageQuery query,
            @RequestParam(required = false) UserStatus status, @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "created_desc") @Pattern(regexp = "created_desc|created_asc|username_asc|email_asc|status") String sort) {
        return ApiResponse.success(adminUserService.list(query, status, keyword, sort));
    }

    /**
     * 启用或禁用用户账号。
     * <p>
     * 只接受 NORMAL 与 DISABLED 两个目标状态；不能操作当前登录账号（SELF_STATUS_CHANGE_FORBIDDEN），
     * 也不能改变管理员账号的状态（ADMIN_STATUS_CHANGE_FORBIDDEN）。目标状态与当前一致按幂等处理；
     * 并发改写失败返回 VERSION_CONFLICT。本接口不提供物理删除。
     *
     * @param authentication 当前管理员身份，用于禁止自我禁用。
     * @param id             目标用户 ID。
     * @param request        目标状态：NORMAL 或 DISABLED。
     * @return 更新后的用户视图。
     */
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AdminUserDtos.View> updateStatus(Authentication authentication, @PathVariable Long id,
            @Valid @RequestBody AdminUserDtos.StatusRequest request) {
        return ApiResponse
                .success(adminUserService.updateStatus(Long.valueOf(authentication.getName()), id, request.status()));
    }
}
