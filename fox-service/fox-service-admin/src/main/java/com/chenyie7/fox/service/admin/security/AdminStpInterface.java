package com.chenyie7.fox.service.admin.security;

import cn.dev33.satoken.stp.StpInterface;
import com.chenyie7.fox.framework.security.StpKit;
import com.chenyie7.fox.service.admin.service.AdminPermissionService;
import java.util.Collections;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Sa-Token 权限数据源：仅处理 loginType=admin，返回管理员启用角色的权限码与角色码。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Component
@RequiredArgsConstructor
public class AdminStpInterface implements StpInterface {

    private final AdminPermissionService adminPermissionService;

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        Long adminId = resolveAdminId(loginId, loginType);
        if (adminId == null) {
            return Collections.emptyList();
        }
        return adminPermissionService.getPermissionCodes(adminId);
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        Long adminId = resolveAdminId(loginId, loginType);
        if (adminId == null) {
            return Collections.emptyList();
        }
        return adminPermissionService.getRoleCodes(adminId);
    }

    private Long resolveAdminId(Object loginId, String loginType) {
        if (!StpKit.ADMIN_TYPE.equals(loginType) || loginId == null) {
            return null;
        }
        try {
            return Long.valueOf(String.valueOf(loginId));
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
