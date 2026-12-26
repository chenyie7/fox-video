package com.chenyie7.fox.service.admin.service;

import com.chenyie7.fox.framework.config.AvatarUrlResolver;
import com.chenyie7.fox.service.admin.entity.Admin;
import com.chenyie7.fox.service.admin.security.CurrentAdminProvider;
import com.chenyie7.fox.service.admin.vo.AdminMeVO;
import com.chenyie7.fox.service.admin.vo.MenuRouteVO;
import java.util.Collections;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 当前登录管理员信息与可见菜单服务。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Service
@RequiredArgsConstructor
public class AdminAuthInfoService {

    private final CurrentAdminProvider currentAdminProvider;

    private final AdminService adminService;

    private final AdminPermissionService adminPermissionService;

    private final AdminMenuService adminMenuService;

    private final AvatarUrlResolver avatarUrlResolver;

    /**
     * 当前管理员资料、角色码与权限码。
     */
    public AdminMeVO getMe() {
        Long adminId = currentAdminProvider.getAdminId();
        Admin admin = adminService.requireActive(adminId);
        AdminMeVO vo = new AdminMeVO();
        vo.setId(admin.getId());
        vo.setUsername(admin.getUsername());
        vo.setNickname(admin.getNickname());
        vo.setAvatarUrl(avatarUrlResolver.resolve(admin.getAvatarUrl()));
        List<String> roles = adminPermissionService.getRoleCodes(adminId);
        List<String> perms = adminPermissionService.getPermissionCodes(adminId);
        vo.setRoles(roles == null ? Collections.emptyList() : roles);
        vo.setPerms(perms == null ? Collections.emptyList() : perms);
        return vo;
    }

    /**
     * 当前管理员可见菜单路由树。
     */
    public List<MenuRouteVO> getMenus() {
        return adminMenuService.routes(currentAdminProvider.getAdminId());
    }
}
