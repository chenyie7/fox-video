package com.chenyie7.fox.service.admin.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.framework.security.StpKit;
import com.chenyie7.fox.service.admin.service.AdminPermissionService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * AdminStpInterfaceTest。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
class AdminStpInterfaceTest {

    private AdminPermissionService adminPermissionService;
    private AdminStpInterface adminStpInterface;

    @BeforeEach
    void setUp() {
        adminPermissionService = mock(AdminPermissionService.class);
        adminStpInterface = new AdminStpInterface(adminPermissionService);
    }

    @Test
    void shouldReturnPermissionCodesWhenLoginTypeIsAdmin() {
        when(adminPermissionService.getPermissionCodes(5L)).thenReturn(List.of("account:list"));

        List<String> perms = adminStpInterface.getPermissionList("5", StpKit.ADMIN_TYPE);

        assertEquals(List.of("account:list"), perms);
    }

    @Test
    void shouldReturnRoleCodesWhenLoginTypeIsAdmin() {
        when(adminPermissionService.getRoleCodes(5L)).thenReturn(List.of("operator"));

        List<String> roles = adminStpInterface.getRoleList(5L, StpKit.ADMIN_TYPE);

        assertEquals(List.of("operator"), roles);
    }

    @Test
    void shouldReturnEmptyWhenLoginTypeIsNotAdmin() {
        List<String> perms = adminStpInterface.getPermissionList("5", StpKit.USER_TYPE);
        List<String> roles = adminStpInterface.getRoleList("5", StpKit.USER_TYPE);

        assertTrue(perms.isEmpty());
        assertTrue(roles.isEmpty());
        verifyNoInteractions(adminPermissionService);
    }

    @Test
    void shouldReturnEmptyWhenLoginIdIsNotNumeric() {
        List<String> perms = adminStpInterface.getPermissionList("not-a-number", StpKit.ADMIN_TYPE);
        List<String> roles = adminStpInterface.getRoleList("not-a-number", StpKit.ADMIN_TYPE);

        assertTrue(perms.isEmpty());
        assertTrue(roles.isEmpty());
        verifyNoInteractions(adminPermissionService);
    }

    @Test
    void shouldReturnEmptyWhenLoginIdIsNull() {
        List<String> perms = adminStpInterface.getPermissionList(null, StpKit.ADMIN_TYPE);

        assertTrue(perms.isEmpty());
        verifyNoInteractions(adminPermissionService);
    }
}
