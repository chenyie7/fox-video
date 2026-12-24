package com.chenyie7.fox.service.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cn.dev33.satoken.secure.BCrypt;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.framework.config.SecurityProperties;
import com.chenyie7.fox.service.auth.dto.CodeLoginRequest;
import com.chenyie7.fox.service.auth.dto.PasswordLoginRequest;
import com.chenyie7.fox.service.auth.dto.RegisterRequest;
import com.chenyie7.fox.service.auth.dto.ResetPasswordRequest;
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
import org.mockito.junit.jupiter.MockitoExtension;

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
    void loginByCodeRegistersNewUserWhenPhoneNotFound() {
        CodeLoginRequest req = new CodeLoginRequest();
        req.setAreaCode(AREA);
        req.setPhone(PHONE);
        req.setCode("123456");
        when(userAuthMapper.selectOne(any())).thenReturn(null);
        User user = activeUser();
        when(userService.createDefaultUser(PHONE)).thenReturn(user);
        when(userSessionManager.login(1L)).thenReturn("jwt-token");

        LoginVO vo = authService.loginByCode(req);

        verify(smsCodeService).verifyCode(AREA, PHONE, SmsScene.LOGIN, "123456");
        ArgumentCaptor<UserAuth> captor = ArgumentCaptor.forClass(UserAuth.class);
        verify(userAuthMapper).insert(captor.capture());
        assertEquals(1L, captor.getValue().getUserId());
        assertEquals(AREA, captor.getValue().getAreaCode());
        assertEquals(PHONE, captor.getValue().getPhone());
        assertNull(captor.getValue().getPassword());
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

        LoginVO vo = authService.loginByCode(req);

        verify(userAuthMapper, never()).insert(any(UserAuth.class));
        assertEquals("jwt-token", vo.getToken());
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

        BizException ex = assertThrows(BizException.class, () -> authService.loginByCode(req));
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

        BizException ex = assertThrows(BizException.class, () -> authService.loginByPassword(req));
        assertEquals(AuthErrorCode.LOGIN_FAILED.getCode(), ex.getCode());
    }

    @Test
    void loginByPasswordReportsPasswordNotSet() {
        PasswordLoginRequest req = new PasswordLoginRequest();
        req.setAreaCode(AREA);
        req.setPhone(PHONE);
        req.setPassword("password123");
        UserAuth auth = new UserAuth();
        auth.setUserId(1L);
        when(userAuthMapper.selectOne(any())).thenReturn(auth);

        BizException ex = assertThrows(BizException.class, () -> authService.loginByPassword(req));
        assertEquals(AuthErrorCode.PASSWORD_NOT_SET.getCode(), ex.getCode());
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

        authService.resetPassword(req);

        verify(smsCodeService).verifyCode(AREA, PHONE, SmsScene.RESET_PASSWORD, "654321");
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

        BizException ex = assertThrows(BizException.class, () -> authService.resetPassword(req));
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

        LoginVO vo = authService.register(req);

        verify(smsCodeService).verifyCode(AREA, PHONE, SmsScene.REGISTER, "123456");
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

        BizException ex = assertThrows(BizException.class, () -> authService.register(req));
        assertEquals(AuthErrorCode.PHONE_ALREADY_REGISTERED.getCode(), ex.getCode());
        verifyNoInteractions(userSessionManager);
    }

    @Test
    void logoutDelegatesToSessionManager() {
        authService.logout();
        verify(userSessionManager).logout();
    }
}
