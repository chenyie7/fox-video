package com.chenyie7.fox.service.admin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.framework.config.AvatarProperties;
import com.chenyie7.fox.framework.config.AvatarUrlResolver;
import com.chenyie7.fox.service.admin.entity.Admin;
import com.chenyie7.fox.service.admin.security.CurrentAdminProvider;
import com.chenyie7.fox.service.admin.vo.AdminMeVO;
import com.chenyie7.fox.service.admin.vo.MenuRouteVO;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * AdminAuthInfoServiceTest。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@ExtendWith(MockitoExtension.class)
class AdminAuthInfoServiceTest {

    @Mock
    private CurrentAdminProvider currentAdminProvider;

    @Mock
    private AdminService adminService;

    @Mock
    private AdminPermissionService adminPermissionService;

    @Mock
    private AdminMenuService adminMenuService;

    private AdminAuthInfoService service;

    @BeforeEach
    void setUp() {
        AvatarProperties avatarProperties = new AvatarProperties();
        avatarProperties.setBaseUrl("https://cdn.example.com");
        avatarProperties.setDefaultPath("/static/avatar/default.png");
        service = new AdminAuthInfoService(currentAdminProvider, adminService,
                adminPermissionService, adminMenuService, new AvatarUrlResolver(avatarProperties));
    }

    @Test
    void shouldReturnProfileWithRoleCodesAndPermissionCodesWhenGettingMe() {
        Admin admin = new Admin();
        admin.setId(5L);
        admin.setUsername("admin");
        admin.setNickname("超级管理员");
        admin.setAvatarUrl("/avatar/a.png");
        when(currentAdminProvider.getAdminId()).thenReturn(5L);
        when(adminService.requireActive(5L)).thenReturn(admin);
        when(adminPermissionService.getRoleCodes(5L)).thenReturn(List.of("super_admin"));
        when(adminPermissionService.getPermissionCodes(5L)).thenReturn(List.of("account:list", "role:list"));

        AdminMeVO vo = service.getMe();

        assertEquals(5L, vo.getId());
        assertEquals("admin", vo.getUsername());
        assertEquals("超级管理员", vo.getNickname());
        assertEquals("https://cdn.example.com/avatar/a.png", vo.getAvatarUrl());
        assertEquals(List.of("super_admin"), vo.getRoles());
        assertEquals(List.of("account:list", "role:list"), vo.getPerms());
    }

    @Test
    void shouldDelegateVisibleMenusToMenuService() {
        List<MenuRouteVO> routes = List.of(new MenuRouteVO());
        when(currentAdminProvider.getAdminId()).thenReturn(5L);
        when(adminMenuService.routes(5L)).thenReturn(routes);

        List<MenuRouteVO> result = service.getMenus();

        assertSame(routes, result);
        verify(adminMenuService).routes(5L);
    }
}
