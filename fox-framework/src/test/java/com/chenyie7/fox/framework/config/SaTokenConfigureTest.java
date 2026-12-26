package com.chenyie7.fox.framework.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.config.SaTokenConfig;
import cn.dev33.satoken.interceptor.SaInterceptor;
import com.chenyie7.fox.framework.security.AdminPermissionInterceptor;
import com.chenyie7.fox.framework.security.StpKit;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.config.annotation.InterceptorRegistration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;

class SaTokenConfigureTest {

    private static final String JWT_SECRET = "test-jwt-secret-key-for-unit-test";

    private SecurityProperties properties;
    private SaTokenConfigure saTokenConfigure;

    @BeforeEach
    void setUp() {
        properties = new SecurityProperties();
        SecurityProperties.Account user = properties.getUser();
        user.setTokenName("fox-user-token");
        user.setTimeout(Duration.ofDays(7));
        user.setActiveTimeout(Duration.ofDays(7));
        user.setAutoRenew(true);
        user.setConcurrent(true);
        user.setReadHeader(true);
        user.setReadCookie(false);
        user.setReadBody(false);
        user.setWhiteList(List.of("/api/auth/register", "/api/auth/login"));
        SecurityProperties.Account admin = properties.getAdmin();
        admin.setTokenName("fox-admin-token");
        admin.setTimeout(Duration.ofHours(2));
        admin.setActiveTimeout(Duration.ofMinutes(30));
        admin.setAutoRenew(true);
        admin.setConcurrent(false);
        admin.setReadHeader(true);
        admin.setReadCookie(false);
        admin.setReadBody(false);
        admin.setWhiteList(List.of("/admin/auth/login"));

        SaTokenConfig globalConfig = new SaTokenConfig();
        globalConfig.setJwtSecretKey(JWT_SECRET);
        saTokenConfigure = new SaTokenConfigure(properties, globalConfig);
    }

    @Test
    void shouldConfigureIndependentTokenSettingsForUserAndAdmin() {
        saTokenConfigure.initStpLogic();

        SaTokenConfig userConfig = StpKit.USER.getConfig();
        assertEquals("fox-user-token", userConfig.getTokenName());
        assertEquals(Duration.ofDays(7).toSeconds(), userConfig.getTimeout());
        assertEquals(Duration.ofDays(7).toSeconds(), userConfig.getActiveTimeout());
        assertTrue(userConfig.getAutoRenew());
        assertTrue(userConfig.getIsConcurrent());
        assertFalse(userConfig.getIsShare());
        assertTrue(userConfig.getIsReadHeader());
        assertFalse(userConfig.getIsReadCookie());
        assertFalse(userConfig.getIsReadBody());
        assertEquals(JWT_SECRET, userConfig.getJwtSecretKey());

        SaTokenConfig adminConfig = StpKit.ADMIN.getConfig();
        assertEquals("fox-admin-token", adminConfig.getTokenName());
        assertEquals(Duration.ofHours(2).toSeconds(), adminConfig.getTimeout());
        assertEquals(Duration.ofMinutes(30).toSeconds(), adminConfig.getActiveTimeout());
        assertTrue(adminConfig.getAutoRenew());
        assertFalse(adminConfig.getIsConcurrent());
        assertFalse(adminConfig.getIsShare());
        assertEquals(JWT_SECRET, adminConfig.getJwtSecretKey());

        assertNotEquals(userConfig.getTokenName(), adminConfig.getTokenName());
        assertNotEquals(StpKit.USER.getLoginType(), StpKit.ADMIN.getLoginType());
    }

    @Test
    void shouldRegisterBothStpLogicsInSaManagerWhenInitialized() {
        saTokenConfigure.initStpLogic();

        assertSame(StpKit.USER, SaManager.getStpLogic(StpKit.USER_TYPE));
        assertSame(StpKit.ADMIN, SaManager.getStpLogic(StpKit.ADMIN_TYPE));
    }

    @Test
    void shouldRegisterUserAndAdminInterceptorsWithPathPatternsAndWhiteLists() {
        InterceptorRegistry registry = mock(InterceptorRegistry.class);
        InterceptorRegistration userRegistration = mock(InterceptorRegistration.class);
        InterceptorRegistration adminRegistration = mock(InterceptorRegistration.class);
        InterceptorRegistration permissionRegistration = mock(InterceptorRegistration.class);
        when(registry.addInterceptor(any(SaInterceptor.class))).thenReturn(userRegistration, adminRegistration);
        when(registry.addInterceptor(any(AdminPermissionInterceptor.class))).thenReturn(permissionRegistration);
        when(userRegistration.addPathPatterns("/api/**")).thenReturn(userRegistration);
        when(adminRegistration.addPathPatterns("/admin/**")).thenReturn(adminRegistration);
        when(permissionRegistration.addPathPatterns("/admin/**")).thenReturn(permissionRegistration);

        saTokenConfigure.addInterceptors(registry);

        verify(registry, times(2)).addInterceptor(any(SaInterceptor.class));
        verify(registry).addInterceptor(any(AdminPermissionInterceptor.class));
        verify(userRegistration).addPathPatterns("/api/**");
        verify(userRegistration).excludePathPatterns(properties.getUser().getWhiteList());
        verify(adminRegistration).addPathPatterns("/admin/**");
        verify(adminRegistration).excludePathPatterns(properties.getAdmin().getWhiteList());
        verify(permissionRegistration).addPathPatterns("/admin/**");
        verify(permissionRegistration).excludePathPatterns(properties.getAdmin().getWhiteList());
    }
}
