package com.chenyie7.fox.service.admin.security;

import com.chenyie7.fox.service.admin.exception.AdminErrorCodeEnum;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCodeEnum;
import com.chenyie7.fox.service.admin.service.AdminPermissionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * AdminAccessGuardTest。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@ExtendWith(MockitoExtension.class)
class AdminAccessGuardTest {

    @Mock
    private CurrentAdminProvider currentAdminProvider;

    @Mock
    private AdminPermissionService adminPermissionService;

    private AdminAccessGuard guard;

    @BeforeEach
    void setUp() {
        guard = new AdminAccessGuard(currentAdminProvider, adminPermissionService);
    }

    @Test
    void shouldReturnCurrentAdminIdFromProvider() {
        when(currentAdminProvider.getAdminId()).thenReturn(9L);

        assertEquals(9L, guard.currentAdminId());
    }

    @Test
    void shouldDelegateSuperAdminCheckToPermissionService() {
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(true);

        assertTrue(guard.isSuperAdmin(9L));
    }

    @Test
    void shouldReportCurrentSuperAdminUsingDelegatedCheck() {
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);

        assertFalse(guard.isCurrentSuperAdmin());
    }

    @Test
    void shouldPassRequireCurrentSuperAdminWhenCurrentAdminIsSuper() {
        when(currentAdminProvider.getAdminId()).thenReturn(1L);
        when(adminPermissionService.isSuperAdmin(1L)).thenReturn(true);

        assertDoesNotThrow(() -> guard.requireCurrentSuperAdmin());
    }

    @Test
    void shouldThrowForbiddenWhenRequireCurrentSuperAdminAndNotSuper() {
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);

        BizException ex = assertThrows(BizException.class, () -> guard.requireCurrentSuperAdmin());

        assertEquals(AdminErrorCodeEnum.SUPER_ADMIN_REQUIRED.getCode(), ex.getCode());
    }

    @Test
    void shouldForbidNonSuperOperatingSuperAdminTarget() {
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);
        when(adminPermissionService.isSuperAdmin(1L)).thenReturn(true);

        BizException ex = assertThrows(BizException.class, () -> guard.requireCanOperateAdmin(1L));

        assertEquals(AdminErrorCodeEnum.SUPER_ADMIN_ACCOUNT_PROTECTED.getCode(), ex.getCode());
    }

    @Test
    void shouldAllowNonSuperOperatingNonSuperTarget() {
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);
        when(adminPermissionService.isSuperAdmin(2L)).thenReturn(false);

        assertDoesNotThrow(() -> guard.requireCanOperateAdmin(2L));
    }

    @Test
    void shouldAllowSuperOperatingSuperAdminTarget() {
        when(currentAdminProvider.getAdminId()).thenReturn(1L);
        when(adminPermissionService.isSuperAdmin(1L)).thenReturn(true);

        assertDoesNotThrow(() -> guard.requireCanOperateAdmin(2L));
    }
}
