package com.chenyie7.fox.admin.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.service.admin.service.AdminAuthInfoService;
import com.chenyie7.fox.service.admin.vo.AdminMeVO;
import com.chenyie7.fox.service.admin.vo.MenuRouteVO;
import com.chenyie7.fox.service.auth.dto.AdminLoginRequest;
import com.chenyie7.fox.service.auth.exception.AdminAuthErrorCode;
import com.chenyie7.fox.service.auth.service.AdminAuthService;
import com.chenyie7.fox.service.auth.vo.AdminLoginVO;
import com.chenyie7.fox.service.auth.vo.AdminVO;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

class AdminAuthControllerTest {

    private MockMvc mockMvc;
    private AdminAuthService adminAuthService;
    private AdminAuthInfoService adminAuthInfoService;

    @BeforeEach
    void setUp() {
        adminAuthService = mock(AdminAuthService.class);
        adminAuthInfoService = mock(AdminAuthInfoService.class);
        mockMvc = AdminMockMvcSupport.build(new AdminAuthController(adminAuthService, adminAuthInfoService));
    }

    @Test
    void shouldReturnAdminTokenWhenLoginSucceeds() throws Exception {
        AdminVO adminVO = new AdminVO();
        adminVO.setId(1L);
        adminVO.setUsername("admin");
        AdminLoginVO vo = new AdminLoginVO();
        vo.setToken("jwt-token");
        vo.setTokenName("fox-admin-token");
        vo.setAdmin(adminVO);
        when(adminAuthService.login(any(AdminLoginRequest.class))).thenReturn(vo);

        mockMvc.perform(post("/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"Admin@123456\"}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.token").value("jwt-token"))
                .andExpect(jsonPath("$.data.tokenName").value("fox-admin-token"))
                .andExpect(jsonPath("$.data.admin.id").isString())
                .andExpect(jsonPath("$.data.admin.id").value("1"))
                .andExpect(jsonPath("$.data.admin.username").value("admin"));

        ArgumentCaptor<AdminLoginRequest> captor = ArgumentCaptor.forClass(AdminLoginRequest.class);
        verify(adminAuthService).login(captor.capture());
        assertEquals("admin", captor.getValue().getUsername());
        assertEquals("Admin@123456", captor.getValue().getPassword());
    }

    @Test
    void shouldReturnBadRequestWhenUsernameMissing() throws Exception {
        mockMvc.perform(post("/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"Admin@123456\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminAuthService);
    }

    @Test
    void shouldReturnBadRequestWhenPasswordTooShort() throws Exception {
        mockMvc.perform(post("/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"123\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminAuthService);
    }

    @Test
    void shouldReturnLoginFailedCodeWhenServiceRejectsCredentials() throws Exception {
        when(adminAuthService.login(any(AdminLoginRequest.class)))
                .thenThrow(new BizException(AdminAuthErrorCode.ADMIN_LOGIN_FAILED));

        mockMvc.perform(post("/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"WrongPass123\"}"))
                .andExpect(jsonPath("$.code").value(AdminAuthErrorCode.ADMIN_LOGIN_FAILED.getCode()));
    }

    @Test
    void shouldReturnOkWhenLogoutSucceeds() throws Exception {
        mockMvc.perform(post("/admin/auth/logout"))
                .andExpect(jsonPath("$.code").value("00000"));

        verify(adminAuthService).logout();
    }

    @Test
    void shouldReturnCurrentAdminInfoWhenMeRequested() throws Exception {
        AdminMeVO vo = new AdminMeVO();
        vo.setId(1L);
        vo.setUsername("admin");
        vo.setNickname("超级管理员");
        vo.setRoles(List.of("super_admin"));
        vo.setPerms(List.of("account:list", "role:list"));
        when(adminAuthInfoService.getMe()).thenReturn(vo);

        mockMvc.perform(get("/admin/auth/me"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.id").isString())
                .andExpect(jsonPath("$.data.id").value("1"))
                .andExpect(jsonPath("$.data.username").value("admin"))
                .andExpect(jsonPath("$.data.roles[0]").value("super_admin"))
                .andExpect(jsonPath("$.data.perms[0]").value("account:list"))
                .andExpect(jsonPath("$.data.perms[1]").value("role:list"));
    }

    @Test
    void shouldReturnVisibleMenuRoutesWhenMenusRequested() throws Exception {
        MenuRouteVO root = new MenuRouteVO();
        root.setId(1L);
        root.setMenuName("系统管理");
        root.setMenuType("DIR");
        root.setPath("/system");
        root.setChildren(new java.util.ArrayList<>());
        MenuRouteVO child = new MenuRouteVO();
        child.setId(2L);
        child.setParentId(1L);
        child.setMenuName("管理员管理");
        child.setMenuType("MENU");
        root.getChildren().add(child);
        when(adminAuthInfoService.getMenus()).thenReturn(List.of(root));

        mockMvc.perform(get("/admin/auth/menus"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data[0].id").isString())
                .andExpect(jsonPath("$.data[0].id").value("1"))
                .andExpect(jsonPath("$.data[0].menuName").value("系统管理"))
                .andExpect(jsonPath("$.data[0].children[0].id").isString())
                .andExpect(jsonPath("$.data[0].children[0].id").value("2"))
                .andExpect(jsonPath("$.data[0].children[0].parentId").isString())
                .andExpect(jsonPath("$.data[0].children[0].parentId").value("1"))
                .andExpect(jsonPath("$.data[0].children[0].menuName").value("管理员管理"));
    }
}
