package com.jiyu.admin.service;

import com.jiyu.admin.projection.AdminUserPageRow;
import com.jiyu.admin.dto.AdminUserDtos;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.common.web.PageQuery;
import com.jiyu.common.web.PageResult;
import com.jiyu.common.web.PageResults;
import com.jiyu.user.enums.UserRole;
import com.jiyu.user.enums.UserStatus;
import com.jiyu.user.entity.UserDO;
import com.jiyu.user.service.UserAccountService;
import com.jiyu.admin.mapper.AdminUserQueryMapper;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 管理端用户管理用例；只做状态切换，不提供用户删除。
 */
@Service
@RequiredArgsConstructor
public class AdminUserService {
    private static final Set<String> SORTS = Set.of("created_desc", "created_asc", "username_asc", "email_asc",
            "status");

    private final AdminUserQueryMapper adminUserQueryMapper;
    private final UserAccountService users;

    @Transactional(readOnly = true)
    public PageResult<AdminUserDtos.View> list(PageQuery query, UserStatus status, String keyword, String sort) {
        if (!SORTS.contains(sort))
            throw new BizException(ErrorCode.VALIDATION_ERROR);
        String normalizedKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        var page = adminUserQueryMapper.selectAdminPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(query.page(), query.size()), status,
                normalizedKeyword, sort);
        return PageResults.of(page, this::toView);
    }

    @Transactional
    public AdminUserDtos.View updateStatus(Long operatorId, Long id, UserStatus nextStatus) {
        if (nextStatus != UserStatus.NORMAL && nextStatus != UserStatus.DISABLED) {
            throw new BizException(ErrorCode.USER_STATUS_INVALID);
        }
        UserDO target = users.findById(id);
        if (target == null || target.getStatus() == UserStatus.DELETED) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
        if (operatorId.equals(id))
            throw new BizException(ErrorCode.SELF_STATUS_CHANGE_FORBIDDEN);
        if (target.getRole() == UserRole.ADMIN) {
            throw new BizException(ErrorCode.ADMIN_STATUS_CHANGE_FORBIDDEN);
        }
        if (target.getStatus() == nextStatus)
            return toView(target);
        if (target.getStatus() != UserStatus.NORMAL && target.getStatus() != UserStatus.DISABLED) {
            throw new BizException(ErrorCode.USER_STATUS_INVALID);
        }
        if (users.transitionStatus(id, target.getStatus(), nextStatus) != 1) {
            UserDO latest = users.findById(id);
            if (latest != null && latest.getStatus() == nextStatus)
                return toView(latest);
            throw new BizException(ErrorCode.VERSION_CONFLICT);
        }
        return toView(require(id));
    }

    private UserDO require(Long id) {
        UserDO user = users.findById(id);
        if (user == null)
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        return user;
    }

    private AdminUserDtos.View toView(AdminUserPageRow row) {
        return new AdminUserDtos.View(row.id(), row.username(), row.nickname(), row.email(), row.role(), row.status(),
                row.emailVerified(), row.createdAt());
    }

    private AdminUserDtos.View toView(UserDO user) {
        return new AdminUserDtos.View(user.getId(), user.getUsername(), user.getNickname(), user.getEmail(),
                user.getRole(), user.getStatus(), user.getEmailVerified(), user.getCreatedAt());
    }
}
