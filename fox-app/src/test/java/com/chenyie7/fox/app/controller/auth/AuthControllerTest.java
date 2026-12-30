package com.chenyie7.fox.app.controller.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import com.chenyie7.fox.service.auth.dto.PasswordLoginRequest;
import com.chenyie7.fox.service.auth.dto.RegisterRequest;
import com.chenyie7.fox.service.auth.dto.ResetPasswordRequest;
import com.chenyie7.fox.service.auth.dto.SendSmsCodeRequest;
import com.chenyie7.fox.service.auth.enums.SmsSceneEnum;
import com.chenyie7.fox.service.auth.service.AuthService;
import com.chenyie7.fox.service.auth.vo.LoginVO;
import com.chenyie7.fox.service.auth.vo.UserVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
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
    void shouldReturnOkAndDelegateWithClientIpWhenSendingSmsCode() throws Exception {
        mockMvc.perform(withClientIp(post("/api/auth/sms-code").contentType(MediaType.APPLICATION_JSON))
                        .content("{\"areaCode\":\"+86\",\"phone\":\"13800138000\",\"scene\":\"LOGIN\"}"))
                .andExpect(jsonPath("$.code").value("00000"));

        ArgumentCaptor<SendSmsCodeRequest> captor = ArgumentCaptor.forClass(SendSmsCodeRequest.class);
        verify(authService).sendSmsCode(captor.capture(), eq(CLIENT_IP));
        assertEquals("+86", captor.getValue().getAreaCode());
        assertEquals("13800138000", captor.getValue().getPhone());
        assertEquals(SmsSceneEnum.LOGIN, captor.getValue().getScene());
    }

    @Test
    void shouldReturnBadRequestWhenAreaCodeInvalid() throws Exception {
        mockMvc.perform(post("/api/auth/sms-code").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"areaCode\":\"86\",\"phone\":\"13800138000\",\"scene\":\"LOGIN\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(authService);
    }

    @Test
    void shouldReturnTokenWhenLoginByCodeSucceeds() throws Exception {
        LoginVO vo = new LoginVO();
        vo.setToken("jwt-token");
        vo.setTokenName("fox-user-token");
        UserVO userVO = new UserVO();
        userVO.setNickname("用户8000");
        vo.setUser(userVO);
        when(authService.loginByCode(any(CodeLoginRequest.class), eq(CLIENT_IP))).thenReturn(vo);

        mockMvc.perform(withClientIp(post("/api/auth/login/code").contentType(MediaType.APPLICATION_JSON))
                        .content("{\"areaCode\":\"+86\",\"phone\":\"13800138000\",\"code\":\"123456\"}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.token").value("jwt-token"))
                .andExpect(jsonPath("$.data.user.id").doesNotExist())
                .andExpect(jsonPath("$.data.user.nickname").value("用户8000"));

        ArgumentCaptor<CodeLoginRequest> captor = ArgumentCaptor.forClass(CodeLoginRequest.class);
        verify(authService).loginByCode(captor.capture(), eq(CLIENT_IP));
        assertEquals("123456", captor.getValue().getCode());
    }

    @Test
    void shouldReturnBadRequestWhenPasswordLoginPasswordTooShort() throws Exception {
        mockMvc.perform(post("/api/auth/login/password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"areaCode\":\"+86\",\"phone\":\"13800138000\",\"password\":\"123\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(authService);
    }

    @Test
    void shouldReturnOkAndDelegateWithClientIpWhenResettingPassword() throws Exception {
        mockMvc.perform(withClientIp(post("/api/auth/password/reset").contentType(MediaType.APPLICATION_JSON))
                        .content("{\"areaCode\":\"+86\",\"phone\":\"13800138000\",\"code\":\"123456\","
                                + "\"newPassword\":\"newpass123\"}"))
                .andExpect(jsonPath("$.code").value("00000"));

        ArgumentCaptor<ResetPasswordRequest> captor = ArgumentCaptor.forClass(ResetPasswordRequest.class);
        verify(authService).resetPassword(captor.capture(), eq(CLIENT_IP));
        assertEquals("123456", captor.getValue().getCode());
        assertEquals("newpass123", captor.getValue().getNewPassword());
    }

    @Test
    void shouldReturnBadRequestWhenNewPasswordTooShort() throws Exception {
        mockMvc.perform(post("/api/auth/password/reset").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"areaCode\":\"+86\",\"phone\":\"13800138000\",\"code\":\"123456\","
                                + "\"newPassword\":\"123\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(authService);
    }

    @Test
    void shouldReturnTokenWhenRegisterSucceeds() throws Exception {
        LoginVO vo = new LoginVO();
        vo.setToken("jwt-token");
        vo.setTokenName("fox-user-token");
        when(authService.register(any(RegisterRequest.class), eq(CLIENT_IP))).thenReturn(vo);

        mockMvc.perform(withClientIp(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON))
                        .content("{\"areaCode\":\"+86\",\"phone\":\"13800138000\",\"code\":\"123456\","
                                + "\"password\":\"password123\"}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.token").value("jwt-token"));

        ArgumentCaptor<RegisterRequest> captor = ArgumentCaptor.forClass(RegisterRequest.class);
        verify(authService).register(captor.capture(), eq(CLIENT_IP));
        assertEquals("13800138000", captor.getValue().getPhone());
    }

    @Test
    void shouldReturnBadRequestWhenRegisterPasswordTooShort() throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"areaCode\":\"+86\",\"phone\":\"13800138000\",\"code\":\"123456\","
                                + "\"password\":\"123\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(authService);
    }

    @Test
    void shouldReturnOkWhenLogoutSucceeds() throws Exception {
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(jsonPath("$.code").value("00000"));

        verify(authService).logout();
    }

    private MockHttpServletRequestBuilder withClientIp(MockHttpServletRequestBuilder builder) {
        return builder.with(request -> {
            request.setRemoteAddr(CLIENT_IP);
            return request;
        });
    }
}
