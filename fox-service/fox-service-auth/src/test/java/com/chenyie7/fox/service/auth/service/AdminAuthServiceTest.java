package com.chenyie7.fox.service.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.framework.config.SecurityProperties;
import com.chenyie7.fox.service.admin.constant.AdminStatus;
import com.chenyie7.fox.service.admin.entity.Admin;
import com.chenyie7.fox.service.admin.exception.AdminErrorCode;
import com.chenyie7.fox.service.admin.service.AdminService;
import com.chenyie7.fox.service.auth.dto.AdminLoginRequest;
import com.chenyie7.fox.service.auth.exception.AdminAuthErrorCode;
import com.chenyie7.fox.service.auth.security.AdminSessionManager;
import com.chenyie7.fox.service.auth.vo.AdminLoginVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCrypt;

@ExtendWith(MockitoExtension.class)
class AdminAuthServiceTest {

    private static final String INIT_PASSWORD_HASH =
            "$2a$10$/Ur0racUpsC60ZfU/LDcluObBYC9mzTceKlLFI/Soc1m87Fk0qnqO";

    @Mock
    private AdminService adminService;

    @Mock
    private AdminSessionManager adminSessionManager;

    private AdminAuthService adminAuthService;

    @BeforeEach
    void setUp() {
        SecurityProperties properties = new SecurityProperties();
        properties.getAdmin().setTokenName("fox-admin-token");
        adminAuthService = new AdminAuthService(adminService, adminSessionManager, properties);
    }

    private Admin activeAdmin() {
        Admin admin = new Admin();
        admin.setId(1L);
        admin.setUsername("admin");
        admin.setPassword(INIT_PASSWORD_HASH);
        admin.setNickname("超级管理员");
        admin.setStatus(AdminStatus.NORMAL);
        return admin;
    }

    private AdminLoginRequest loginRequest(String username, String password) {
        AdminLoginRequest request = new AdminLoginRequest();
        request.setUsername(username);
        request.setPassword(password);
        return request;
    }

    @Test
    void loginSucceedsWithInitialAdminPassword() {
        Admin admin = activeAdmin();
        when(adminService.findByUsername("admin")).thenReturn(admin);
        when(adminService.requireActive(1L)).thenReturn(admin);
        when(adminSessionManager.login(1L)).thenReturn("jwt-token");

        AdminLoginVO vo = adminAuthService.login(loginRequest("admin", "Admin@123456"));

        assertEquals("jwt-token", vo.getToken());
        assertEquals("fox-admin-token", vo.getTokenName());
        assertEquals(1L, vo.getAdmin().getId());
        assertEquals("admin", vo.getAdmin().getUsername());
        assertEquals("超级管理员", vo.getAdmin().getNickname());
        verify(adminService).updateLastLoginTime(1L);
    }

    @Test
    void loginFailsWhenUsernameUnknown() {
        when(adminService.findByUsername("nobody")).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> adminAuthService.login(loginRequest("nobody", "Admin@123456")));

        assertEquals(AdminAuthErrorCode.ADMIN_LOGIN_FAILED.getCode(), ex.getCode());
        verify(adminSessionManager, never()).login(anyLong());
        verify(adminService, never()).updateLastLoginTime(anyLong());
    }

    @Test
    void loginFailsWhenPasswordWrong() {
        when(adminService.findByUsername("admin")).thenReturn(activeAdmin());

        BizException ex = assertThrows(BizException.class,
                () -> adminAuthService.login(loginRequest("admin", "WrongPass123")));

        assertEquals(AdminAuthErrorCode.ADMIN_LOGIN_FAILED.getCode(), ex.getCode());
        verify(adminSessionManager, never()).login(anyLong());
        verify(adminService, never()).updateLastLoginTime(anyLong());
    }

    @Test
    void loginRunsPasswordCheckForUnknownUsernameToAvoidTimingLeak() {
        when(adminService.findByUsername("nobody")).thenReturn(null);
        try (MockedStatic<BCrypt> bcrypt = mockStatic(BCrypt.class)) {
            bcrypt.when(() -> BCrypt.checkpw(eq("Admin@123456"), anyString())).thenReturn(false);

            BizException ex = assertThrows(BizException.class,
                    () -> adminAuthService.login(loginRequest("nobody", "Admin@123456")));

            assertEquals(AdminAuthErrorCode.ADMIN_LOGIN_FAILED.getCode(), ex.getCode());
            bcrypt.verify(() -> BCrypt.checkpw(eq("Admin@123456"), anyString()));
        }
        verify(adminSessionManager, never()).login(anyLong());
    }

    @Test
    void loginFailsWhenStoredPasswordMissing() {
        Admin admin = activeAdmin();
        admin.setPassword(null);
        when(adminService.findByUsername("admin")).thenReturn(admin);

        BizException ex = assertThrows(BizException.class,
                () -> adminAuthService.login(loginRequest("admin", "Admin@123456")));

        assertEquals(AdminAuthErrorCode.ADMIN_LOGIN_FAILED.getCode(), ex.getCode());
        verify(adminSessionManager, never()).login(anyLong());
        verify(adminService, never()).updateLastLoginTime(anyLong());
    }

    @Test
    void loginRejectsDisabledAdmin() {
        Admin admin = activeAdmin();
        when(adminService.findByUsername("admin")).thenReturn(admin);
        when(adminService.requireActive(1L)).thenThrow(new BizException(AdminErrorCode.ADMIN_DISABLED));

        BizException ex = assertThrows(BizException.class,
                () -> adminAuthService.login(loginRequest("admin", "Admin@123456")));

        assertEquals(AdminErrorCode.ADMIN_DISABLED.getCode(), ex.getCode());
        verify(adminSessionManager, never()).login(anyLong());
        verify(adminService, never()).updateLastLoginTime(anyLong());
    }

    @Test
    void logoutDelegatesToSessionManager() {
        adminAuthService.logout();

        verify(adminSessionManager).logout();
    }
}
