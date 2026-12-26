package com.chenyie7.fox.framework.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import cn.dev33.satoken.exception.NotPermissionException;
import cn.dev33.satoken.stp.StpLogic;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * AdminPermissionInterceptorTest。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
class AdminPermissionInterceptorTest {

    private StpLogic adminStpLogic;
    private AdminPermissionInterceptor interceptor;

    @BeforeEach
    void setUp() {
        adminStpLogic = mock(StpLogic.class);
        interceptor = new AdminPermissionInterceptor(adminStpLogic);
    }

    @Test
    void shouldDeriveModuleActionPermissionAndCheckItWhenPathMatchesConvention() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/admin/account/list");

        boolean result = interceptor.preHandle(request, new MockHttpServletResponse(), new Object());

        assertTrue(result);
        verify(adminStpLogic).checkLogin();
        verify(adminStpLogic).checkPermission("account:list");
    }

    @Test
    void shouldKeepKebabCaseActionWhenDerivingPermission() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/admin/account/reset-password");

        boolean result = interceptor.preHandle(request, new MockHttpServletResponse(), new Object());

        assertTrue(result);
        verify(adminStpLogic).checkPermission("account:reset-password");
    }

    @Test
    void shouldStripContextPathWhenDerivingPermission() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/admin-api/admin/role/assign-menu");
        request.setContextPath("/admin-api");

        boolean result = interceptor.preHandle(request, new MockHttpServletResponse(), new Object());

        assertTrue(result);
        verify(adminStpLogic).checkPermission("role:assign-menu");
    }

    @Test
    void shouldIgnoreTrailingSlashWhenDerivingPermission() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/admin/menu/tree/");

        boolean result = interceptor.preHandle(request, new MockHttpServletResponse(), new Object());

        assertTrue(result);
        verify(adminStpLogic).checkPermission("menu:tree");
    }

    @Test
    void shouldOnlyRequireLoginWhenPathIsLoginOnlyException() {
        String[] paths = {"/admin/auth/me", "/admin/auth/menus", "/admin/auth/logout"};
        for (String path : paths) {
            StpLogic logic = mock(StpLogic.class);
            AdminPermissionInterceptor target = new AdminPermissionInterceptor(logic);
            MockHttpServletRequest request = new MockHttpServletRequest("GET", path);

            boolean result = target.preHandle(request, new MockHttpServletResponse(), new Object());

            assertTrue(result);
            verify(logic).checkLogin();
            verify(logic, never()).checkPermission(org.mockito.ArgumentMatchers.anyString());
        }
    }

    @Test
    void shouldRejectPathWhenItDoesNotMatchAdminModuleActionConvention() {
        String[] paths = {"/admin/account", "/admin/account/list/extra", "/api/user/me", "/admin/Account/list"};
        for (String path : paths) {
            StpLogic logic = mock(StpLogic.class);
            AdminPermissionInterceptor target = new AdminPermissionInterceptor(logic);
            MockHttpServletRequest request = new MockHttpServletRequest("GET", path);

            assertThrows(NotPermissionException.class,
                    () -> target.preHandle(request, new MockHttpServletResponse(), new Object()));
            verify(logic, never()).checkPermission(org.mockito.ArgumentMatchers.anyString());
        }
    }

    @Test
    void shouldPropagateNotPermissionExceptionWhenStpLogicDeniesPermission() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/admin/role/list");
        doThrow(new NotPermissionException("role:list", "admin"))
                .when(adminStpLogic).checkPermission("role:list");

        assertThrows(NotPermissionException.class,
                () -> interceptor.preHandle(request, new MockHttpServletResponse(), new Object()));
    }

    @Test
    void shouldDerivePermissionCodeFromConvention() {
        assertEquals("account:list", AdminPermissionInterceptor.derivePermission("/admin/account/list"));
        assertEquals("account:reset-password",
                AdminPermissionInterceptor.derivePermission("/admin/account/reset-password"));
        assertNull(AdminPermissionInterceptor.derivePermission("/admin/account"));
        assertNull(AdminPermissionInterceptor.derivePermission("/admin/account/list/more"));
        assertNull(AdminPermissionInterceptor.derivePermission(null));
        assertNull(AdminPermissionInterceptor.derivePermission("/admin/a_b/list"));
    }

    @Test
    void shouldResolvePathWithoutContextPathAndTrailingSlash() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/ctx/admin/menu/tree/");
        request.setContextPath("/ctx");

        assertEquals("/admin/menu/tree", AdminPermissionInterceptor.resolvePath(request));
    }

    @Test
    void shouldResolveRootPathWhenUriIsEmpty() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("");

        assertEquals("/", AdminPermissionInterceptor.resolvePath(request));
    }
}
