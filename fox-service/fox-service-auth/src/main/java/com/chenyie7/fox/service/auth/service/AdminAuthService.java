package com.chenyie7.fox.service.auth.service;

import cn.dev33.satoken.secure.BCrypt;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.framework.config.SecurityProperties;
import com.chenyie7.fox.service.admin.entity.Admin;
import com.chenyie7.fox.service.admin.service.AdminService;
import com.chenyie7.fox.service.auth.dto.AdminLoginRequest;
import com.chenyie7.fox.service.auth.exception.AdminAuthErrorCode;
import com.chenyie7.fox.service.auth.security.AdminSessionManager;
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

    /**
     * 用户不存在或未设置密码时用于等时校验的占位哈希，避免通过响应耗时枚举用户名。
     */
    private static final String DUMMY_PASSWORD_HASH =
            "$2a$10$BD6TDtBOyliHRAbHIQNAHuYnCqnlnhJVTAqgs0f.gpgSV83WSJ2B6";

    private final AdminService adminService;

    private final AdminSessionManager adminSessionManager;

    private final SecurityProperties securityProperties;

    /**
     * 用户名密码登录。
     */
    public AdminLoginVO login(AdminLoginRequest request) {
        Admin found = adminService.findByUsername(request.getUsername());
        if (found == null) {
            BCrypt.checkpw(request.getPassword(), DUMMY_PASSWORD_HASH);
            throw new BizException(AdminAuthErrorCode.ADMIN_LOGIN_FAILED);
        }
        if (found.getPassword() == null) {
            BCrypt.checkpw(request.getPassword(), DUMMY_PASSWORD_HASH);
            throw new BizException(AdminAuthErrorCode.ADMIN_LOGIN_FAILED);
        }
        if (!BCrypt.checkpw(request.getPassword(), found.getPassword())) {
            throw new BizException(AdminAuthErrorCode.ADMIN_LOGIN_FAILED);
        }
        Admin admin = adminService.requireActive(found.getId());
        String token = adminSessionManager.login(admin.getId());
        adminService.updateLastLoginTime(admin.getId());
        AdminLoginVO vo = new AdminLoginVO();
        vo.setToken(token);
        vo.setTokenName(securityProperties.getAdmin().getTokenName());
        vo.setAdmin(AdminVO.from(admin));
        return vo;
    }

    /**
     * 退出登录。
     */
    public void logout() {
        adminSessionManager.logout();
    }
}
