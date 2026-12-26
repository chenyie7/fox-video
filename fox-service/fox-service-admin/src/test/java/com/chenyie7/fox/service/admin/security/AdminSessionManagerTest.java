package com.chenyie7.fox.service.admin.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cn.dev33.satoken.stp.StpLogic;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * AdminSessionManagerTest。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
class AdminSessionManagerTest {

    private StpLogic adminStpLogic;
    private AdminSessionManager sessionManager;

    @BeforeEach
    void setUp() {
        adminStpLogic = mock(StpLogic.class);
        sessionManager = new AdminSessionManager(adminStpLogic);
    }

    @Test
    void shouldLoginAndReturnTokenValue() {
        when(adminStpLogic.getTokenValue()).thenReturn("jwt-token");

        String token = sessionManager.login(5L);

        assertEquals("jwt-token", token);
        verify(adminStpLogic).login(5L);
    }

    @Test
    void shouldLogoutCurrentAdmin() {
        sessionManager.logout();

        verify(adminStpLogic).logout();
    }

    @Test
    void shouldKickoutAdminById() {
        sessionManager.kickout(5L);

        verify(adminStpLogic).kickout(5L);
    }
}
