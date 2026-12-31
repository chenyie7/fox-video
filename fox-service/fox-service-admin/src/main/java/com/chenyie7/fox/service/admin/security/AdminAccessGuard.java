package com.chenyie7.fox.service.admin.security;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.service.admin.exception.AdminErrorCodeEnum;
import com.chenyie7.fox.service.admin.service.AdminPermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 管理端操作权限守卫：当前管理员身份、超管判定与防越权校验。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Component
@RequiredArgsConstructor
public class AdminAccessGuard {

    private final CurrentAdminProvider currentAdminProvider;

    private final AdminPermissionService adminPermissionService;

    /**
     * 当前登录管理员 ID。
     */
    public Long currentAdminId() {
        return currentAdminProvider.getAdminId();
    }

    /**
     * 指定管理员是否拥有超级管理员角色。
     */
    public boolean isSuperAdmin(Long adminId) {
        return adminPermissionService.isSuperAdmin(adminId);
    }

    /**
     * 当前登录管理员是否为超级管理员。
     */
    public boolean isCurrentSuperAdmin() {
        return isSuperAdmin(currentAdminId());
    }

    /**
     * 要求当前管理员必须是超级管理员。
     */
    public void requireCurrentSuperAdmin() {
        if (!isCurrentSuperAdmin()) {
            throw new BizException(AdminErrorCodeEnum.SUPER_ADMIN_REQUIRED);
        }
    }

    /**
     * 非超管不能对超级管理员账号执行任何管理操作。
     */
    public void requireCanOperateAdmin(Long targetAdminId) {
        if (!isCurrentSuperAdmin() && isSuperAdmin(targetAdminId)) {
            throw new BizException(AdminErrorCodeEnum.SUPER_ADMIN_ACCOUNT_PROTECTED);
        }
    }
}
