package com.chenyie7.fox.service.auth.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.chenyie7.fox.framework.exception.GlobalExceptionHandler;
import com.chenyie7.fox.service.auth.dto.CodeLoginRequest;
import com.chenyie7.fox.service.auth.dto.ResetPasswordRequest;
import com.chenyie7.fox.service.auth.dto.SendSmsCodeRequest;
import com.chenyie7.fox.service.auth.service.AuthService;
import com.chenyie7.fox.service.auth.vo.LoginVO;
import com.chenyie7.fox.service.auth.vo.UserVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class AuthControllerTest {

    private static final String CLIENT_IP = "203.0.113.7";

    private MockMvc mockMvc;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = mock(AuthService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(authService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void sendSmsCodeReturnsOk() throws Exception {
        mockMvc.perform(post("/api/auth/sms-code").contentType(MediaType.APPLICATION_JSON)
                        .with(request -> {
                            request.setRemoteAddr(CLIENT_IP);
                            return request;
                        })
                        .content("{\"areaCode\":\"+86\",\"phone\":\"13800138000\",\"scene\":\"LOGIN\"}"))
                .andExpect(jsonPath("$.code").value("00000"));
        verify(authService).sendSmsCode(any(SendSmsCodeRequest.class), eq(CLIENT_IP));
    }

    @Test
    void sendSmsCodeRejectsInvalidAreaCode() throws Exception {
        mockMvc.perform(post("/api/auth/sms-code").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"areaCode\":\"86\",\"phone\":\"13800138000\",\"scene\":\"LOGIN\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));
        verifyNoInteractions(authService);
    }

    @Test
    void loginByCodeReturnsToken() throws Exception {
        LoginVO vo = new LoginVO();
        vo.setToken("jwt-token");
        vo.setTokenName("fox-user-token");
        UserVO userVO = new UserVO();
        userVO.setId(1L);
        vo.setUser(userVO);
        when(authService.loginByCode(any(CodeLoginRequest.class), eq(CLIENT_IP))).thenReturn(vo);

        mockMvc.perform(post("/api/auth/login/code").contentType(MediaType.APPLICATION_JSON)
                        .with(request -> {
                            request.setRemoteAddr(CLIENT_IP);
                            return request;
                        })
                        .content("{\"areaCode\":\"+86\",\"phone\":\"13800138000\",\"code\":\"123456\"}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.token").value("jwt-token"));
    }

    @Test
    void loginByPasswordRejectsShortPassword() throws Exception {
        mockMvc.perform(post("/api/auth/login/password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"areaCode\":\"+86\",\"phone\":\"13800138000\",\"password\":\"123\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));
        verifyNoInteractions(authService);
    }

    @Test
    void resetPasswordReturnsOk() throws Exception {
        mockMvc.perform(post("/api/auth/password/reset").contentType(MediaType.APPLICATION_JSON)
                        .with(request -> {
                            request.setRemoteAddr(CLIENT_IP);
                            return request;
                        })
                        .content("{\"areaCode\":\"+86\",\"phone\":\"13800138000\",\"code\":\"123456\",\"newPassword\":\"newpass123\"}"))
                .andExpect(jsonPath("$.code").value("00000"));
        verify(authService).resetPassword(any(ResetPasswordRequest.class), eq(CLIENT_IP));
    }

    @Test
    void registerReturnsToken() throws Exception {
        LoginVO vo = new LoginVO();
        vo.setToken("jwt-token");
        vo.setTokenName("fox-user-token");
        when(authService.register(any(), eq(CLIENT_IP))).thenReturn(vo);

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .with(request -> {
                            request.setRemoteAddr(CLIENT_IP);
                            return request;
                        })
                        .content("{\"areaCode\":\"+86\",\"phone\":\"13800138000\",\"code\":\"123456\",\"password\":\"password123\"}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.token").value("jwt-token"));
    }

    @Test
    void registerRejectsShortPassword() throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"areaCode\":\"+86\",\"phone\":\"13800138000\",\"code\":\"123456\",\"password\":\"123\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));
        verifyNoInteractions(authService);
    }

    @Test
    void logoutReturnsOk() throws Exception {
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(jsonPath("$.code").value("00000"));
        verify(authService).logout();
    }
}
