package com.chenyie7.fox.service.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.framework.config.AvatarProperties;
import com.chenyie7.fox.framework.config.AvatarUrlResolver;
import com.chenyie7.fox.framework.config.SecurityProperties;
import com.chenyie7.fox.framework.transaction.TransactionUtils;
import com.chenyie7.fox.service.auth.dto.CodeLoginRequest;
import com.chenyie7.fox.service.auth.dto.PasswordLoginRequest;
import com.chenyie7.fox.service.auth.dto.RegisterRequest;
import com.chenyie7.fox.service.auth.dto.ResetPasswordRequest;
import com.chenyie7.fox.service.auth.dto.SendSmsCodeRequest;
import com.chenyie7.fox.service.auth.entity.UserAuth;
import com.chenyie7.fox.service.auth.enums.SmsSceneEnum;
import com.chenyie7.fox.service.auth.exception.AuthErrorCodeEnum;
import com.chenyie7.fox.service.auth.mapper.UserAuthMapper;
import com.chenyie7.fox.service.auth.security.UserSessionManager;
import com.chenyie7.fox.service.auth.vo.LoginVO;
import com.chenyie7.fox.service.interaction.api.CoinAccountApi;
import com.chenyie7.fox.service.user.constant.UserStatus;
import com.chenyie7.fox.service.user.entity.User;
import com.chenyie7.fox.service.user.exception.UserErrorCodeEnum;
import com.chenyie7.fox.service.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCrypt;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String AREA = "+86";
    private static final String PHONE = "13800138000";
    private static final String IP = "203.0.113.7";

    @Mock
    private UserAuthMapper userAuthMapper;

    @Mock
    private UserService userService;

    @Mock
    private SmsCodeService smsCodeService;

    @Mock
    private UserSessionManager userSessionManager;

    @Mock
    private CoinAccountApi coinAccountApi;

    @Mock
    private PlatformTransactionManager transactionManager;

    @Mock
    private TransactionStatus transactionStatus;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        lenient().when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(transactionStatus);
        SecurityProperties properties = new SecurityProperties();
        properties.getUser().setTokenName("fox-user-token");
        AvatarProperties avatarProperties = new AvatarProperties();
        avatarProperties.setBaseUrl("https://cdn.example.com");
        avatarProperties.setDefaultPath("/static/avatar/default.png");
        authService = new AuthService(userAuthMapper, userService, smsCodeService, userSessionManager, properties,
                new AvatarUrlResolver(avatarProperties), coinAccountApi,
                new TransactionUtils(new TransactionTemplate(transactionManager)));
    }

    @Test
    void shouldDelegateSmsCodeWithClientIpWhenSendingSmsCode() {
        SendSmsCodeRequest req = new SendSmsCodeRequest();
        req.setAreaCode(AREA);
        req.setPhone(PHONE);
        req.setScene(SmsSceneEnum.LOGIN);

        authService.sendSmsCode(req, IP);

        verify(smsCodeService).sendCode(AREA, PHONE, SmsSceneEnum.LOGIN, IP);
    }

    @Test
    void shouldCreateUserAndLoginWhenLoginByCodeAndPhoneNotRegistered() {
        CodeLoginRequest req = codeLoginRequest();
        when(userAuthMapper.selectOne(any())).thenReturn(null);
        when(userService.createDefaultUser(PHONE)).thenReturn(activeUser(1L));
        when(userSessionManager.login(1L)).thenReturn("jwt-token");

        LoginVO vo = authService.loginByCode(req, IP);

        verify(smsCodeService).verifyCode(AREA, PHONE, SmsSceneEnum.LOGIN, "123456", IP);
        ArgumentCaptor<UserAuth> captor = ArgumentCaptor.forClass(UserAuth.class);
        verify(userAuthMapper).insert(captor.capture());
        assertEquals(1L, captor.getValue().getUserId());
        assertEquals(AREA, captor.getValue().getAreaCode());
        assertEquals(PHONE, captor.getValue().getPhone());
        assertNotNull(captor.getValue().getPassword());
        assertFalse(PasswordVerification.matches("password123", captor.getValue().getPassword()));
        verify(userService, never()).deleteById(anyLong());
        assertEquals("jwt-token", vo.getToken());
        assertEquals("fox-user-token", vo.getTokenName());
        assertEquals("用户8000", vo.getUser().getNickname());
        verify(userService).updateLastLoginTime(1L);
        verify(transactionManager).commit(transactionStatus);
        verify(coinAccountApi).initOnRegister(1L);
        verify(coinAccountApi).grantDailyLoginCoin(1L);
    }

    @Test
    void shouldLoginExistingUserWhenLoginByCodeAndPhoneRegistered() {
        CodeLoginRequest req = codeLoginRequest();
        UserAuth auth = auth(1L);
        auth.setUserId(1L);
        when(userAuthMapper.selectOne(any())).thenReturn(auth);
        when(userService.requireActive(1L)).thenReturn(activeUser(1L));
        when(userSessionManager.login(1L)).thenReturn("jwt-token");

        LoginVO vo = authService.loginByCode(req, IP);

        assertEquals("jwt-token", vo.getToken());
        assertEquals("用户8000", vo.getUser().getNickname());
        verify(userAuthMapper, never()).insert(any(UserAuth.class));
        verify(userService, never()).createDefaultUser(anyString());
        verify(userService).updateLastLoginTime(1L);
        verify(coinAccountApi, never()).initOnRegister(anyLong());
        verify(coinAccountApi).grantDailyLoginCoin(1L);
    }

    @Test
    void shouldLoginExistingUserWhenLoginByCodeRegisterConflicts() {
        CodeLoginRequest req = codeLoginRequest();
        UserAuth existing = auth(1L);
        existing.setUserId(9L);
        when(userAuthMapper.selectOne(any())).thenReturn(null, existing);
        when(userService.createDefaultUser(PHONE)).thenReturn(activeUser(1L));
        when(userAuthMapper.insert(any(UserAuth.class))).thenThrow(new DuplicateKeyException("duplicate"));
        when(userService.requireActive(9L)).thenReturn(activeUser(9L));
        when(userSessionManager.login(9L)).thenReturn("jwt-token");

        LoginVO vo = authService.loginByCode(req, IP);

        verify(transactionManager).rollback(transactionStatus);
        verify(transactionManager, never()).commit(any(TransactionStatus.class));
        verify(userService, never()).deleteById(anyLong());
        verify(userService).requireActive(9L);
        assertEquals("jwt-token", vo.getToken());
        assertEquals("用户8000", vo.getUser().getNickname());
        verify(userService).updateLastLoginTime(9L);
        verify(coinAccountApi, never()).initOnRegister(anyLong());
        verify(coinAccountApi).grantDailyLoginCoin(9L);
    }

    @Test
    void shouldRethrowConflictWhenLoginByCodeConflictAndExistingUserMissing() {
        CodeLoginRequest req = codeLoginRequest();
        DuplicateKeyException duplicate = new DuplicateKeyException("duplicate");
        when(userAuthMapper.selectOne(any())).thenReturn(null);
        when(userService.createDefaultUser(PHONE)).thenReturn(activeUser(1L));
        when(userAuthMapper.insert(any(UserAuth.class))).thenThrow(duplicate);

        DuplicateKeyException ex = assertThrows(DuplicateKeyException.class,
                () -> authService.loginByCode(req, IP));

        assertSame(duplicate, ex);
        verify(transactionManager).rollback(transactionStatus);
        verify(userService, never()).deleteById(anyLong());
        verify(userService, never()).requireActive(anyLong());
        verify(userSessionManager, never()).login(anyLong());
    }

    @Test
    void shouldRollbackAndRethrowWhenLoginByCodeInsertFails() {
        CodeLoginRequest req = codeLoginRequest();
        RuntimeException insertError = new RuntimeException("db 异常");
        when(userAuthMapper.selectOne(any())).thenReturn(null);
        when(userService.createDefaultUser(PHONE)).thenReturn(activeUser(1L));
        when(userAuthMapper.insert(any(UserAuth.class))).thenThrow(insertError);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> authService.loginByCode(req, IP));

        assertSame(insertError, ex);
        verify(transactionManager).rollback(transactionStatus);
        verify(userService, never()).deleteById(anyLong());
        verify(userSessionManager, never()).login(anyLong());
    }

    @Test
    void shouldRollbackAndRethrowWhenLoginByCodeRegisterCoinInitFails() {
        CodeLoginRequest req = codeLoginRequest();
        RuntimeException coinError = new RuntimeException("coin db 异常");
        when(userAuthMapper.selectOne(any())).thenReturn(null);
        when(userService.createDefaultUser(PHONE)).thenReturn(activeUser(1L));
        doThrow(coinError).when(coinAccountApi).initOnRegister(1L);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> authService.loginByCode(req, IP));

        assertSame(coinError, ex);
        verify(transactionManager).rollback(transactionStatus);
        verify(userService, never()).deleteById(anyLong());
        verify(userSessionManager, never()).login(anyLong());
    }

    @Test
    void shouldRejectDisabledUserWhenLoginByCode() {
        CodeLoginRequest req = codeLoginRequest();
        UserAuth auth = auth(1L);
        auth.setUserId(1L);
        when(userAuthMapper.selectOne(any())).thenReturn(auth);
        when(userService.requireActive(1L)).thenThrow(new BizException(UserErrorCodeEnum.USER_DISABLED));

        BizException ex = assertThrows(BizException.class, () -> authService.loginByCode(req, IP));

        assertEquals(UserErrorCodeEnum.USER_DISABLED.getCode(), ex.getCode());
        verify(userSessionManager, never()).login(anyLong());
    }

    @Test
    void shouldLoginWhenLoginByPasswordAndPasswordMatches() {
        PasswordLoginRequest req = passwordLoginRequest("password123");
        UserAuth auth = auth(1L);
        auth.setUserId(1L);
        auth.setPassword(BCrypt.hashpw("password123", BCrypt.gensalt()));
        when(userAuthMapper.selectOne(any())).thenReturn(auth);
        when(userService.requireActive(1L)).thenReturn(activeUser(1L));
        when(userSessionManager.login(1L)).thenReturn("jwt-token");

        LoginVO vo = authService.loginByPassword(req);

        assertEquals("jwt-token", vo.getToken());
        assertEquals("fox-user-token", vo.getTokenName());
        verify(userService).updateLastLoginTime(1L);
    }

    @Test
    void shouldThrowLoginFailedWhenLoginByPasswordAndPhoneUnknown() {
        PasswordLoginRequest req = passwordLoginRequest("password123");
        when(userAuthMapper.selectOne(any())).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> authService.loginByPassword(req));

        assertEquals(AuthErrorCodeEnum.LOGIN_FAILED.getCode(), ex.getCode());
        verify(userSessionManager, never()).login(anyLong());
        verify(userService, never()).updateLastLoginTime(anyLong());
    }

    @Test
    void shouldThrowLoginFailedWhenLoginByPasswordAndStoredPasswordMissing() {
        PasswordLoginRequest req = passwordLoginRequest("password123");
        UserAuth auth = auth(1L);
        auth.setUserId(1L);
        when(userAuthMapper.selectOne(any())).thenReturn(auth);

        BizException ex = assertThrows(BizException.class, () -> authService.loginByPassword(req));

        assertEquals(AuthErrorCodeEnum.LOGIN_FAILED.getCode(), ex.getCode());
        verify(userSessionManager, never()).login(anyLong());
    }

    @Test
    void shouldThrowLoginFailedWhenLoginByPasswordAndPasswordWrong() {
        PasswordLoginRequest req = passwordLoginRequest("wrongpass");
        UserAuth auth = auth(1L);
        auth.setUserId(1L);
        auth.setPassword(BCrypt.hashpw("password123", BCrypt.gensalt()));
        when(userAuthMapper.selectOne(any())).thenReturn(auth);

        BizException ex = assertThrows(BizException.class, () -> authService.loginByPassword(req));

        assertEquals(AuthErrorCodeEnum.LOGIN_FAILED.getCode(), ex.getCode());
        verify(userSessionManager, never()).login(anyLong());
    }

    @Test
    void shouldRejectDisabledUserWhenLoginByPassword() {
        PasswordLoginRequest req = passwordLoginRequest("password123");
        UserAuth auth = auth(1L);
        auth.setUserId(1L);
        auth.setPassword(BCrypt.hashpw("password123", BCrypt.gensalt()));
        when(userAuthMapper.selectOne(any())).thenReturn(auth);
        when(userService.requireActive(1L)).thenThrow(new BizException(UserErrorCodeEnum.USER_DISABLED));

        BizException ex = assertThrows(BizException.class, () -> authService.loginByPassword(req));

        assertEquals(UserErrorCodeEnum.USER_DISABLED.getCode(), ex.getCode());
        verify(userSessionManager, never()).login(anyLong());
    }

    @Test
    void shouldVerifyResetSceneAndUpdateHashedPasswordWhenResettingPassword() {
        ResetPasswordRequest req = resetPasswordRequest();
        UserAuth auth = auth(7L);
        auth.setUserId(1L);
        when(userAuthMapper.selectOne(any())).thenReturn(auth);

        authService.resetPassword(req, IP);

        verify(smsCodeService).verifyCode(AREA, PHONE, SmsSceneEnum.RESET_PASSWORD, "654321", IP);
        ArgumentCaptor<UserAuth> captor = ArgumentCaptor.forClass(UserAuth.class);
        verify(userAuthMapper).updateById(captor.capture());
        assertEquals(7L, captor.getValue().getId());
        assertNotEquals("newpass123", captor.getValue().getPassword());
        assertTrue(BCrypt.checkpw("newpass123", captor.getValue().getPassword()));
        assertNull(captor.getValue().getPhone());
    }

    @Test
    void shouldThrowAccountNotFoundWhenResettingPasswordAndAccountMissing() {
        ResetPasswordRequest req = resetPasswordRequest();
        when(userAuthMapper.selectOne(any())).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> authService.resetPassword(req, IP));

        assertEquals(AuthErrorCodeEnum.ACCOUNT_NOT_FOUND.getCode(), ex.getCode());
        verify(userAuthMapper, never()).updateById(any(UserAuth.class));
    }

    @Test
    void shouldCreateUserAndAuthAndLoginWhenRegistering() {
        RegisterRequest req = registerRequest("小明");
        User user = activeUser(1L);
        user.setNickname("小明");
        user.setAvatarUrl("/avatar/1.png");
        when(userAuthMapper.selectOne(any())).thenReturn(null);
        when(userService.createDefaultUser(PHONE, "小明")).thenReturn(user);
        when(userSessionManager.login(1L)).thenReturn("jwt-token");

        LoginVO vo = authService.register(req, IP);

        verify(smsCodeService).verifyCode(AREA, PHONE, SmsSceneEnum.REGISTER, "123456", IP);
        ArgumentCaptor<UserAuth> captor = ArgumentCaptor.forClass(UserAuth.class);
        verify(userAuthMapper).insert(captor.capture());
        assertEquals(1L, captor.getValue().getUserId());
        assertEquals(AREA, captor.getValue().getAreaCode());
        assertEquals(PHONE, captor.getValue().getPhone());
        assertTrue(BCrypt.checkpw("password123", captor.getValue().getPassword()));
        assertEquals("jwt-token", vo.getToken());
        assertEquals("小明", vo.getUser().getNickname());
        assertEquals("https://cdn.example.com/avatar/1.png", vo.getUser().getAvatarUrl());
        verify(userService).updateLastLoginTime(1L);
        verify(transactionManager).commit(transactionStatus);
        verify(coinAccountApi).initOnRegister(1L);
        verify(coinAccountApi).grantDailyLoginCoin(1L);
    }

    @Test
    void shouldRejectExistingPhoneWhenRegistering() {
        RegisterRequest req = registerRequest(null);
        UserAuth existing = auth(1L);
        existing.setUserId(1L);
        when(userAuthMapper.selectOne(any())).thenReturn(existing);

        BizException ex = assertThrows(BizException.class, () -> authService.register(req, IP));

        assertEquals(AuthErrorCodeEnum.PHONE_ALREADY_REGISTERED.getCode(), ex.getCode());
        verify(userService, never()).createDefaultUser(anyString(), any());
        verify(userAuthMapper, never()).insert(any(UserAuth.class));
        verifyNoInteractions(userSessionManager, coinAccountApi);
    }

    @Test
    void shouldRollbackAndThrowRegisteredWhenRegisterInsertConflicts() {
        RegisterRequest req = registerRequest(null);
        when(userAuthMapper.selectOne(any())).thenReturn(null);
        when(userService.createDefaultUser(PHONE, null)).thenReturn(activeUser(1L));
        when(userAuthMapper.insert(any(UserAuth.class))).thenThrow(new DuplicateKeyException("duplicate"));

        BizException ex = assertThrows(BizException.class, () -> authService.register(req, IP));

        assertEquals(AuthErrorCodeEnum.PHONE_ALREADY_REGISTERED.getCode(), ex.getCode());
        verify(transactionManager).rollback(transactionStatus);
        verify(userService, never()).deleteById(anyLong());
        verify(userSessionManager, never()).login(anyLong());
        verifyNoInteractions(coinAccountApi);
    }

    @Test
    void shouldRollbackAndRethrowWhenRegisterInsertFails() {
        RegisterRequest req = registerRequest(null);
        RuntimeException insertError = new RuntimeException("db 异常");
        when(userAuthMapper.selectOne(any())).thenReturn(null);
        when(userService.createDefaultUser(PHONE, null)).thenReturn(activeUser(1L));
        when(userAuthMapper.insert(any(UserAuth.class))).thenThrow(insertError);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> authService.register(req, IP));

        assertSame(insertError, ex);
        verify(transactionManager).rollback(transactionStatus);
        verify(userService, never()).deleteById(anyLong());
        verify(userSessionManager, never()).login(anyLong());
        verifyNoInteractions(coinAccountApi);
    }

    @Test
    void shouldRollbackAndRethrowWhenRegisterCoinInitFails() {
        RegisterRequest req = registerRequest(null);
        RuntimeException coinError = new RuntimeException("coin db 异常");
        when(userAuthMapper.selectOne(any())).thenReturn(null);
        when(userService.createDefaultUser(PHONE, null)).thenReturn(activeUser(1L));
        doThrow(coinError).when(coinAccountApi).initOnRegister(1L);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> authService.register(req, IP));

        assertSame(coinError, ex);
        verify(transactionManager).rollback(transactionStatus);
        verify(userService, never()).deleteById(anyLong());
        verify(userSessionManager, never()).login(anyLong());
    }

    @Test
    void shouldStillLoginWhenDailyLoginCoinGrantFails() {
        CodeLoginRequest req = codeLoginRequest();
        UserAuth auth = auth(1L);
        auth.setUserId(1L);
        when(userAuthMapper.selectOne(any())).thenReturn(auth);
        when(userService.requireActive(1L)).thenReturn(activeUser(1L));
        when(userSessionManager.login(1L)).thenReturn("jwt-token");
        doThrow(new RuntimeException("coin db 异常")).when(coinAccountApi).grantDailyLoginCoin(1L);

        LoginVO vo = authService.loginByCode(req, IP);

        assertEquals("jwt-token", vo.getToken());
        verify(userService).updateLastLoginTime(1L);
        verify(coinAccountApi).grantDailyLoginCoin(1L);
    }

    @Test
    void shouldDelegateLogoutToSessionManager() {
        authService.logout();

        verify(userSessionManager).logout();
    }

    private User activeUser(Long id) {
        User user = new User();
        user.setId(id);
        user.setNickname("用户8000");
        user.setStatus(UserStatus.NORMAL);
        return user;
    }

    private UserAuth auth(Long id) {
        UserAuth auth = new UserAuth();
        auth.setId(id);
        return auth;
    }

    private CodeLoginRequest codeLoginRequest() {
        CodeLoginRequest req = new CodeLoginRequest();
        req.setAreaCode(AREA);
        req.setPhone(PHONE);
        req.setCode("123456");
        return req;
    }

    private PasswordLoginRequest passwordLoginRequest(String password) {
        PasswordLoginRequest req = new PasswordLoginRequest();
        req.setAreaCode(AREA);
        req.setPhone(PHONE);
        req.setPassword(password);
        return req;
    }

    private ResetPasswordRequest resetPasswordRequest() {
        ResetPasswordRequest req = new ResetPasswordRequest();
        req.setAreaCode(AREA);
        req.setPhone(PHONE);
        req.setCode("654321");
        req.setNewPassword("newpass123");
        return req;
    }

    private RegisterRequest registerRequest(String nickname) {
        RegisterRequest req = new RegisterRequest();
        req.setAreaCode(AREA);
        req.setPhone(PHONE);
        req.setCode("123456");
        req.setPassword("password123");
        req.setNickname(nickname);
        return req;
    }
}
