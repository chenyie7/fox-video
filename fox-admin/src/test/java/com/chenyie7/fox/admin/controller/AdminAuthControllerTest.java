package com.chenyie7.fox.admin.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.framework.exception.GlobalExceptionHandler;
import com.chenyie7.fox.service.auth.dto.AdminLoginRequest;
import com.chenyie7.fox.service.auth.exception.AdminAuthErrorCode;
import com.chenyie7.fox.service.auth.service.AdminAuthService;
import com.chenyie7.fox.service.auth.vo.AdminLoginVO;
import com.chenyie7.fox.service.auth.vo.AdminVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class AdminAuthControllerTest {

    private MockMvc mockMvc;
    private AdminAuthService adminAuthService;

    @BeforeEach
    void setUp() {
        adminAuthService = mock(AdminAuthService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new AdminAuthController(adminAuthService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldReturnAdminTokenWhenLoginSucceeds() throws Exception {
        AdminVO adminVO = new AdminVO();
        adminVO.setId("1");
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
}
