package com.chenyie7.fox.service.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.framework.config.SecurityProperties;
import com.chenyie7.fox.service.auth.dto.CodeLoginRequest;
import com.chenyie7.fox.service.auth.dto.PasswordLoginRequest;
import com.chenyie7.fox.service.auth.dto.RegisterRequest;
import com.chenyie7.fox.service.auth.dto.ResetPasswordRequest;
import com.chenyie7.fox.service.auth.dto.SendSmsCodeRequest;
import com.chenyie7.fox.service.auth.entity.UserAuth;
import com.chenyie7.fox.service.auth.enums.SmsScene;
import com.chenyie7.fox.service.auth.exception.AuthErrorCode;
import com.chenyie7.fox.service.auth.mapper.UserAuthMapper;
import com.chenyie7.fox.service.auth.security.UserSessionManager;
import com.chenyie7.fox.service.auth.vo.LoginVO;
import com.chenyie7.fox.service.user.constant.UserStatus;
import com.chenyie7.fox.service.user.entity.User;
import com.chenyie7.fox.service.user.exception.UserErrorCode;
import com.chenyie7.fox.service.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCrypt;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserAuthMapper userAuthMapper;
    @Mock
    private UserService userService;
    @Mock
    private SmsCodeService smsCodeService;
    @Mock
    private UserSessionManager userSessionManager;

    private AuthService authService;

    private static final String AREA = "+86";
    private static final String PHONE = "13800138000";
    private static final String IP = "203.0.113.7";

    @BeforeEach
    void setUp() {
        SecurityProperties properties = new SecurityProperties();
        properties.getUser().setTokenName("fox-user-token");
        authService = new AuthService(userAuthMapper, userService, smsCodeService, userSessionManager, properties);
    }

    private User activeUser() {
        User user = new User();
        user.setId(1L);
        user.setNickname("用户8000");
        user.setStatus(UserStatus.NORMAL);
        return user;
    }

    @Test
    void sendSmsCodeDelegatesWithClientIp() {
        SendSmsCodeRequest req = new SendSmsCodeRequest();
        req.setAreaCode(AREA);
        req.setPhone(PHONE);
        req.setScene(SmsScene.LOGIN);

        authService.sendSmsCode(req, IP);

        verify(smsCodeService).sendCode(AREA, PHONE, SmsScene.LOGIN, IP);
    }

    @Test
    void loginByCodeRegistersNewUserWhenPhoneNotFound() {
        CodeLoginRequest req = new CodeLoginRequest();
        req.setAreaCode(AREA);
        req.setPhone(PHONE);
        req.setCode("123456");
        when(userAuthMapper.selectOne(any())).thenReturn(null);
        User user = activeUser();
        when(userService.createDefaultUser(PHONE)).thenReturn(user);
        when(userSessionManager.login(1L)).thenReturn("jwt-token");

        LoginVO vo = authService.loginByCode(req, IP);

        verify(smsCodeService).verifyCode(AREA, PHONE, SmsScene.LOGIN, "123456", IP);
        ArgumentCaptor<UserAuth> captor = ArgumentCaptor.forClass(UserAuth.class);
        verify(userAuthMapper).insert(captor.capture());
        assertEquals(1L, captor.getValue().getUserId());
        assertEquals(AREA, captor.getValue().getAreaCode());
        assertEquals(PHONE, captor.getValue().getPhone());
        assertNull(captor.getValue().getPassword());
        verify(userService, never()).deleteById(anyLong());
        assertEquals("jwt-token", vo.getToken());
        assertEquals("fox-user-token", vo.getTokenName());
        assertEquals(1L, vo.getUser().getId());
        assertEquals("用户8000", vo.getUser().getNickname());
        verify(userService).updateLastLoginTime(1L);
    }

    @Test
    void loginByCodeLogsInExistingActiveUser() {
        CodeLoginRequest req = new CodeLoginRequest();
        req.setAreaCode(AREA);
        req.setPhone(PHONE);
        req.setCode("123456");
        UserAuth auth = new UserAuth();
        auth.setUserId(1L);
        when(userAuthMapper.selectOne(any())).thenReturn(auth);
        when(userService.requireActive(1L)).thenReturn(activeUser());
        when(userSessionManager.login(1L)).thenReturn("jwt-token");

        LoginVO vo = authService.loginByCode(req, IP);

        verify(userAuthMapper, never()).insert(any(UserAuth.class));
        verify(userService, never()).createDefaultUser(anyString());
        assertEquals("jwt-token", vo.getToken());
    }

    @Test
    void loginByCodeFallsBackToExistingUserWhenRegisterConflicts() {
        CodeLoginRequest req = new CodeLoginRequest();
        req.setAreaCode(AREA);
        req.setPhone(PHONE);
        req.setCode("123456");
        UserAuth existing = new UserAuth();
        existing.setUserId(9L);
        when(userAuthMapper.selectOne(any())).thenReturn(null, existing);
        when(userService.createDefaultUser(PHONE)).thenReturn(activeUser());
        when(userAuthMapper.insert(any(UserAuth.class))).thenThrow(new DuplicateKeyException("duplicate"));
        User existingUser = activeUser();
        existingUser.setId(9L);
        when(userService.requireActive(9L)).thenReturn(existingUser);
        when(userSessionManager.login(9L)).thenReturn("jwt-token");

        LoginVO vo = authService.loginByCode(req, IP);

        verify(userService).deleteById(1L);
        verify(userAuthMapper, times(2)).selectOne(any());
        verify(userService).requireActive(9L);
        assertEquals("jwt-token", vo.getToken());
        assertEquals(9L, vo.getUser().getId());
    }

    @Test
    void loginByCodeRethrowsWhenConflictAndExistingUserMissing() {
        CodeLoginRequest req = new CodeLoginRequest();
        req.setAreaCode(AREA);
        req.setPhone(PHONE);
        req.setCode("123456");
        DuplicateKeyException duplicate = new DuplicateKeyException("duplicate");
        when(userAuthMapper.selectOne(any())).thenReturn(null);
        when(userService.createDefaultUser(PHONE)).thenReturn(activeUser());
        when(userAuthMapper.insert(any(UserAuth.class))).thenThrow(duplicate);

        DuplicateKeyException ex = assertThrows(DuplicateKeyException.class,
                () -> authService.loginByCode(req, IP));

        assertEquals(duplicate, ex);
        verify(userService).deleteById(1L);
        verify(userAuthMapper, times(2)).selectOne(any());
        verify(userService, never()).requireActive(anyLong());
        verify(userSessionManager, never()).login(anyLong());
    }

    @Test
    void loginByCodeCleansUpCreatedUserOnOtherInsertError() {
        CodeLoginRequest req = new CodeLoginRequest();
        req.setAreaCode(AREA);
        req.setPhone(PHONE);
        req.setCode("123456");
        RuntimeException insertError = new RuntimeException("db 异常");
        when(userAuthMapper.selectOne(any())).thenReturn(null);
        when(userService.createDefaultUser(PHONE)).thenReturn(activeUser());
        when(userAuthMapper.insert(any(UserAuth.class))).thenThrow(insertError);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> authService.loginByCode(req, IP));

        assertEquals(insertError, ex);
        verify(userService).deleteById(1L);
        verify(userSessionManager, never()).login(anyLong());
    }

    @Test
    void loginByCodeRethrowsInsertErrorWhenCleanupAlsoFails() {
        CodeLoginRequest req = new CodeLoginRequest();
        req.setAreaCode(AREA);
        req.setPhone(PHONE);
        req.setCode("123456");
        RuntimeException insertError = new RuntimeException("db 异常");
        when(userAuthMapper.selectOne(any())).thenReturn(null);
        when(userService.createDefaultUser(PHONE)).thenReturn(activeUser());
        when(userAuthMapper.insert(any(UserAuth.class))).thenThrow(insertError);
        doThrow(new RuntimeException("清理失败")).when(userService).deleteById(1L);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> authService.loginByCode(req, IP));

        assertEquals(insertError, ex);
        verify(userSessionManager, never()).login(anyLong());
    }

    @Test
    void loginByCodeRejectsDisabledUser() {
        CodeLoginRequest req = new CodeLoginRequest();
        req.setAreaCode(AREA);
        req.setPhone(PHONE);
        req.setCode("123456");
        UserAuth auth = new UserAuth();
        auth.setUserId(1L);
        when(userAuthMapper.selectOne(any())).thenReturn(auth);
        when(userService.requireActive(1L)).thenThrow(new BizException(UserErrorCode.USER_DISABLED));

        BizException ex = assertThrows(BizException.class, () -> authService.loginByCode(req, IP));
        assertEquals(UserErrorCode.USER_DISABLED.getCode(), ex.getCode());
        verify(userSessionManager, never()).login(anyLong());
    }

    @Test
    void loginByPasswordSucceeds() {
        PasswordLoginRequest req = new PasswordLoginRequest();
        req.setAreaCode(AREA);
        req.setPhone(PHONE);
        req.setPassword("password123");
        UserAuth auth = new UserAuth();
        auth.setUserId(1L);
        auth.setPassword(BCrypt.hashpw("password123", BCrypt.gensalt()));
        when(userAuthMapper.selectOne(any())).thenReturn(auth);
        when(userService.requireActive(1L)).thenReturn(activeUser());
        when(userSessionManager.login(1L)).thenReturn("jwt-token");

        LoginVO vo = authService.loginByPassword(req);
        assertEquals("jwt-token", vo.getToken());
        verify(userService).updateLastLoginTime(1L);
    }

    @Test
    void loginByPasswordFailsWhenPhoneUnknown() {
        PasswordLoginRequest req = new PasswordLoginRequest();
        req.setAreaCode(AREA);
        req.setPhone(PHONE);
        req.setPassword("password123");
        when(userAuthMapper.selectOne(any())).thenReturn(null);
        try (MockedStatic<BCrypt> bcrypt = mockStatic(BCrypt.class)) {
            bcrypt.when(() -> BCrypt.checkpw(anyString(), anyString())).thenReturn(false);

            BizException ex = assertThrows(BizException.class, () -> authService.loginByPassword(req));

            assertEquals(AuthErrorCode.LOGIN_FAILED.getCode(), ex.getCode());
            bcrypt.verify(() -> BCrypt.checkpw(eq("password123"), anyString()));
        }
        verify(userSessionManager, never()).login(anyLong());
    }

    @Test
    void loginByPasswordFailsWhenPasswordNotSet() {
        PasswordLoginRequest req = new PasswordLoginRequest();
        req.setAreaCode(AREA);
        req.setPhone(PHONE);
        req.setPassword("password123");
        UserAuth auth = new UserAuth();
        auth.setUserId(1L);
        when(userAuthMapper.selectOne(any())).thenReturn(auth);
        try (MockedStatic<BCrypt> bcrypt = mockStatic(BCrypt.class)) {
            bcrypt.when(() -> BCrypt.checkpw(anyString(), anyString())).thenReturn(false);

            BizException ex = assertThrows(BizException.class, () -> authService.loginByPassword(req));

            assertEquals(AuthErrorCode.LOGIN_FAILED.getCode(), ex.getCode());
            bcrypt.verify(() -> BCrypt.checkpw(eq("password123"), anyString()));
        }
        verify(userSessionManager, never()).login(anyLong());
    }

    @Test
    void loginByPasswordFailsOnWrongPassword() {
        PasswordLoginRequest req = new PasswordLoginRequest();
        req.setAreaCode(AREA);
        req.setPhone(PHONE);
        req.setPassword("wrongpass");
        UserAuth auth = new UserAuth();
        auth.setUserId(1L);
        auth.setPassword(BCrypt.hashpw("password123", BCrypt.gensalt()));
        when(userAuthMapper.selectOne(any())).thenReturn(auth);

        BizException ex = assertThrows(BizException.class, () -> authService.loginByPassword(req));
        assertEquals(AuthErrorCode.LOGIN_FAILED.getCode(), ex.getCode());
    }

    @Test
    void loginByPasswordRejectsDisabledUser() {
        PasswordLoginRequest req = new PasswordLoginRequest();
        req.setAreaCode(AREA);
        req.setPhone(PHONE);
        req.setPassword("password123");
        UserAuth auth = new UserAuth();
        auth.setUserId(1L);
        auth.setPassword(BCrypt.hashpw("password123", BCrypt.gensalt()));
        when(userAuthMapper.selectOne(any())).thenReturn(auth);
        when(userService.requireActive(1L)).thenThrow(new BizException(UserErrorCode.USER_DISABLED));

        BizException ex = assertThrows(BizException.class, () -> authService.loginByPassword(req));
        assertEquals(UserErrorCode.USER_DISABLED.getCode(), ex.getCode());
        verify(userSessionManager, never()).login(anyLong());
    }

    @Test
    void resetPasswordVerifiesResetSceneAndHashesPassword() {
        ResetPasswordRequest req = new ResetPasswordRequest();
        req.setAreaCode(AREA);
        req.setPhone(PHONE);
        req.setCode("654321");
        req.setNewPassword("newpass123");
        UserAuth auth = new UserAuth();
        auth.setId(7L);
        auth.setUserId(1L);
        when(userAuthMapper.selectOne(any())).thenReturn(auth);

        authService.resetPassword(req, IP);

        verify(smsCodeService).verifyCode(AREA, PHONE, SmsScene.RESET_PASSWORD, "654321", IP);
        ArgumentCaptor<UserAuth> captor = ArgumentCaptor.forClass(UserAuth.class);
        verify(userAuthMapper).updateById(captor.capture());
        assertEquals(7L, captor.getValue().getId());
        assertNotEquals("newpass123", captor.getValue().getPassword());
        assertTrue(BCrypt.checkpw("newpass123", captor.getValue().getPassword()));
    }

    @Test
    void resetPasswordFailsWhenAccountNotFound() {
        ResetPasswordRequest req = new ResetPasswordRequest();
        req.setAreaCode(AREA);
        req.setPhone(PHONE);
        req.setCode("654321");
        req.setNewPassword("newpass123");
        when(userAuthMapper.selectOne(any())).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> authService.resetPassword(req, IP));
        assertEquals(AuthErrorCode.ACCOUNT_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void registerCreatesUserAndAuthWithHashedPassword() {
        RegisterRequest req = new RegisterRequest();
        req.setAreaCode(AREA);
        req.setPhone(PHONE);
        req.setCode("123456");
        req.setPassword("password123");
        req.setNickname("小明");
        when(userAuthMapper.selectOne(any())).thenReturn(null);
        User user = activeUser();
        user.setNickname("小明");
        when(userService.createDefaultUser(PHONE, "小明")).thenReturn(user);
        when(userSessionManager.login(1L)).thenReturn("jwt-token");

        LoginVO vo = authService.register(req, IP);

        verify(smsCodeService).verifyCode(AREA, PHONE, SmsScene.REGISTER, "123456", IP);
        ArgumentCaptor<UserAuth> captor = ArgumentCaptor.forClass(UserAuth.class);
        verify(userAuthMapper).insert(captor.capture());
        assertEquals(1L, captor.getValue().getUserId());
        assertEquals(AREA, captor.getValue().getAreaCode());
        assertEquals(PHONE, captor.getValue().getPhone());
        assertTrue(BCrypt.checkpw("password123", captor.getValue().getPassword()));
        assertEquals("jwt-token", vo.getToken());
        assertEquals("小明", vo.getUser().getNickname());
        verify(userService).updateLastLoginTime(1L);
    }

    @Test
    void registerRejectsExistingPhone() {
        RegisterRequest req = new RegisterRequest();
        req.setAreaCode(AREA);
        req.setPhone(PHONE);
        req.setCode("123456");
        req.setPassword("password123");
        UserAuth existing = new UserAuth();
        existing.setUserId(1L);
        when(userAuthMapper.selectOne(any())).thenReturn(existing);

        BizException ex = assertThrows(BizException.class, () -> authService.register(req, IP));
        assertEquals(AuthErrorCode.PHONE_ALREADY_REGISTERED.getCode(), ex.getCode());
        verifyNoInteractions(userSessionManager);
    }

    @Test
    void logoutDelegatesToSessionManager() {
        authService.logout();
        verify(userSessionManager).logout();
    }
}
