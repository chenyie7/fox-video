package com.chenyie7.fox.service.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.framework.config.AvatarProperties;
import com.chenyie7.fox.framework.config.AvatarUrlResolver;
import com.chenyie7.fox.framework.config.SecurityProperties;
import com.chenyie7.fox.service.admin.constant.AdminStatus;
import com.chenyie7.fox.service.admin.entity.Admin;
import com.chenyie7.fox.service.admin.exception.AdminErrorCodeEnum;
import com.chenyie7.fox.service.admin.service.AdminService;
import com.chenyie7.fox.service.auth.dto.AdminLoginRequest;
import com.chenyie7.fox.service.auth.exception.AdminAuthErrorCodeEnum;
import com.chenyie7.fox.service.admin.security.AdminSessionManager;
import com.chenyie7.fox.service.auth.vo.AdminLoginVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCrypt;

@ExtendWith(MockitoExtension.class)
class AdminAuthServiceTest {

    private static final String RAW_PASSWORD = "Admin@123456";
    private static final String PASSWORD_HASH = BCrypt.hashpw(RAW_PASSWORD, BCrypt.gensalt());

    @Mock
    private AdminService adminService;

    @Mock
    private AdminSessionManager adminSessionManager;

    private AdminAuthService adminAuthService;

    @BeforeEach
    void setUp() {
        SecurityProperties properties = new SecurityProperties();
        properties.getAdmin().setTokenName("fox-admin-token");
        AvatarProperties avatarProperties = new AvatarProperties();
        avatarProperties.setBaseUrl("https://cdn.example.com");
        avatarProperties.setDefaultPath("/static/avatar/default.png");
        adminAuthService = new AdminAuthService(adminService, adminSessionManager, properties,
                new AvatarUrlResolver(avatarProperties));
    }

    @Test
    void shouldReturnTokenAndAdminInfoWhenLoginSucceeds() {
        Admin admin = activeAdmin();
        when(adminService.findByUsername("admin")).thenReturn(admin);
        when(adminService.requireActive(1L)).thenReturn(admin);
        when(adminSessionManager.login(1L)).thenReturn("jwt-token");

        AdminLoginVO vo = adminAuthService.login(loginRequest("admin", RAW_PASSWORD));

        assertEquals("jwt-token", vo.getToken());
        assertEquals("fox-admin-token", vo.getTokenName());
        assertEquals("1", vo.getAdmin().getId());
        assertEquals("admin", vo.getAdmin().getUsername());
        assertEquals("超级管理员", vo.getAdmin().getNickname());
        assertEquals("https://cdn.example.com/static/avatar/default.png", vo.getAdmin().getAvatarUrl());
        verify(adminService).updateLastLoginTime(1L);
    }

    @Test
    void shouldThrowLoginFailedWhenUsernameUnknown() {
        when(adminService.findByUsername("nobody")).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> adminAuthService.login(loginRequest("nobody", RAW_PASSWORD)));

        assertEquals(AdminAuthErrorCodeEnum.ADMIN_LOGIN_FAILED.getCode(), ex.getCode());
        verify(adminSessionManager, never()).login(anyLong());
        verify(adminService, never()).updateLastLoginTime(anyLong());
    }

    @Test
    void shouldThrowLoginFailedWhenPasswordWrong() {
        when(adminService.findByUsername("admin")).thenReturn(activeAdmin());

        BizException ex = assertThrows(BizException.class,
                () -> adminAuthService.login(loginRequest("admin", "WrongPass123")));

        assertEquals(AdminAuthErrorCodeEnum.ADMIN_LOGIN_FAILED.getCode(), ex.getCode());
        verify(adminSessionManager, never()).login(anyLong());
        verify(adminService, never()).updateLastLoginTime(anyLong());
    }

    @Test
    void shouldThrowLoginFailedWhenStoredPasswordMissing() {
        Admin admin = activeAdmin();
        admin.setPassword(null);
        when(adminService.findByUsername("admin")).thenReturn(admin);

        BizException ex = assertThrows(BizException.class,
                () -> adminAuthService.login(loginRequest("admin", RAW_PASSWORD)));

        assertEquals(AdminAuthErrorCodeEnum.ADMIN_LOGIN_FAILED.getCode(), ex.getCode());
        verify(adminSessionManager, never()).login(anyLong());
        verify(adminService, never()).updateLastLoginTime(anyLong());
    }

    @Test
    void shouldThrowDisabledWhenAdminDisabled() {
        Admin admin = activeAdmin();
        when(adminService.findByUsername("admin")).thenReturn(admin);
        when(adminService.requireActive(1L)).thenThrow(new BizException(AdminErrorCodeEnum.ADMIN_DISABLED));

        BizException ex = assertThrows(BizException.class,
                () -> adminAuthService.login(loginRequest("admin", RAW_PASSWORD)));

        assertEquals(AdminErrorCodeEnum.ADMIN_DISABLED.getCode(), ex.getCode());
        verify(adminSessionManager, never()).login(anyLong());
        verify(adminService, never()).updateLastLoginTime(anyLong());
    }

    @Test
    void shouldDelegateLogoutToSessionManager() {
        adminAuthService.logout();

        verify(adminSessionManager).logout();
    }

    private Admin activeAdmin() {
        Admin admin = new Admin();
        admin.setId(1L);
        admin.setUsername("admin");
        admin.setPassword(PASSWORD_HASH);
        admin.setNickname("超级管理员");
        admin.setAvatarUrl("/static/avatar/default.png");
        admin.setStatus(AdminStatus.NORMAL);
        return admin;
    }

    private AdminLoginRequest loginRequest(String username, String password) {
        AdminLoginRequest request = new AdminLoginRequest();
        request.setUsername(username);
        request.setPassword(password);
        return request;
    }
}
