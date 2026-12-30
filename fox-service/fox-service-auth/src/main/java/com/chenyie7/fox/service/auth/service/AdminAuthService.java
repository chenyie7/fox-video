package com.chenyie7.fox.service.auth.service;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.framework.config.AvatarUrlResolver;
import com.chenyie7.fox.framework.config.SecurityProperties;
import com.chenyie7.fox.service.admin.entity.Admin;
import com.chenyie7.fox.service.admin.service.AdminService;
import com.chenyie7.fox.service.auth.dto.AdminLoginRequest;
import com.chenyie7.fox.service.auth.exception.AdminAuthErrorCodeEnum;
import com.chenyie7.fox.service.admin.security.AdminSessionManager;
import com.chenyie7.fox.service.auth.vo.AdminLoginVO;
import com.chenyie7.fox.service.auth.vo.AdminVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 管理端认证服务：用户名密码登录、退出登录。
 */
@Service
@RequiredArgsConstructor
public class AdminAuthService {

    private final AdminService adminService;

    private final AdminSessionManager adminSessionManager;

    private final SecurityProperties securityProperties;

    private final AvatarUrlResolver avatarUrlResolver;

    /**
     * 用户名密码登录。
     */
    public AdminLoginVO login(AdminLoginRequest request) {
        Admin found = adminService.findByUsername(request.getUsername());
        String storedHash = found == null ? null : found.getPassword();
        boolean matched = PasswordVerification.matches(request.getPassword(), storedHash);
        if (found == null || !matched) {
            throw new BizException(AdminAuthErrorCodeEnum.ADMIN_LOGIN_FAILED);
        }
        Admin admin = adminService.requireActive(found.getId());
        String token = adminSessionManager.login(admin.getId());
        adminService.updateLastLoginTime(admin.getId());
        AdminLoginVO vo = new AdminLoginVO();
        vo.setToken(token);
        vo.setTokenName(securityProperties.getAdmin().getTokenName());
        vo.setAdmin(AdminVO.from(admin, avatarUrlResolver.resolve(admin.getAvatarUrl())));
        return vo;
    }

    /**
     * 退出登录。
     */
    public void logout() {
        adminSessionManager.logout();
    }
}
