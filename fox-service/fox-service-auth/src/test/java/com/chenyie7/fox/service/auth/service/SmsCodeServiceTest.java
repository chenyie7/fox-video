package com.chenyie7.fox.service.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.service.auth.enums.SmsScene;
import com.chenyie7.fox.service.auth.exception.AuthErrorCode;
import com.chenyie7.fox.service.auth.sms.SmsSender;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;

@ExtendWith(MockitoExtension.class)
class SmsCodeServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private SmsSender smsSender;
    @InjectMocks
    private SmsCodeService smsCodeService;

    private static final String AREA = "+86";
    private static final String PHONE = "13800138000";
    private static final String IP = "203.0.113.7";
    private static final String LOGIN_CODE_KEY = "fox:auth:sms:code:LOGIN:+86:13800138000";
    private static final String LOGIN_COOLDOWN_KEY = "fox:auth:sms:cooldown:LOGIN:+86:13800138000";
    private static final String LOGIN_ATTEMPTS_KEY = "fox:auth:sms:attempts:LOGIN:+86:13800138000";
    private static final String IP_SEND_KEY = "fox:auth:sms:rate:ip:" + IP;
    private static final String PHONE_SEND_KEY = "fox:auth:sms:rate:phone:+86:13800138000";
    private static final String GLOBAL_SEND_KEY = "fox:auth:sms:rate:global";
    private static final String IP_VERIFY_FAIL_KEY = "fox:auth:sms:verify-fail:ip:" + IP;
    private static final String PHONE_VERIFY_FAIL_KEY =
            "fox:auth:sms:verify-fail:phone:LOGIN:+86:13800138000";

    @SuppressWarnings("unchecked")
    private void stubReserve(Long result) {
        when(redisTemplate.execute(eq(SmsCodeService.SEND_RESERVE_SCRIPT), anyList(), any(Object[].class)))
                .thenReturn(result);
    }

    @SuppressWarnings("unchecked")
    private void stubVerify(Long result) {
        when(redisTemplate.execute(eq(SmsCodeService.VERIFY_CODE_SCRIPT), anyList(), any(Object[].class)))
                .thenReturn(result);
    }

    @Test
    void sendCodeReservesQuotasStoresCodeAndCallsSender() {
        stubReserve(2L);

        smsCodeService.sendCode(AREA, PHONE, SmsScene.LOGIN, IP);

        ArgumentCaptor<String> codeCaptor = ArgumentCaptor.forClass(String.class);
        verify(redisTemplate).execute(eq(SmsCodeService.SEND_RESERVE_SCRIPT),
                eq(List.of(LOGIN_CODE_KEY, LOGIN_COOLDOWN_KEY, LOGIN_ATTEMPTS_KEY,
                        IP_SEND_KEY, PHONE_SEND_KEY, GLOBAL_SEND_KEY)),
                codeCaptor.capture(),
                eq("60"), eq("300"),
                eq("10"), eq("3600"),
                eq("10"), eq("86400"),
                eq("300"), eq("3600"));
        assertTrue(codeCaptor.getValue().matches("\\d{6}"));
        verify(smsSender).send(AREA, PHONE, codeCaptor.getValue());
    }

    @Test
    void sendCodeRejectsWhenCooldownOrQuotaDenied() {
        stubReserve(0L);

        BizException ex = assertThrows(BizException.class,
                () -> smsCodeService.sendCode(AREA, PHONE, SmsScene.LOGIN, IP));

        assertEquals(AuthErrorCode.SMS_CODE_TOO_FREQUENT.getCode(), ex.getCode());
        verifyNoInteractions(smsSender);
    }

    @Test
    void sendCodeRejectsWhenQuotaExceeded() {
        stubReserve(1L);

        BizException ex = assertThrows(BizException.class,
                () -> smsCodeService.sendCode(AREA, PHONE, SmsScene.LOGIN, IP));

        assertEquals(AuthErrorCode.SMS_CODE_TOO_FREQUENT.getCode(), ex.getCode());
        verifyNoInteractions(smsSender);
    }

    @Test
    void sendCodeRejectsWhenReservationReturnsNull() {
        stubReserve(null);

        BizException ex = assertThrows(BizException.class,
                () -> smsCodeService.sendCode(AREA, PHONE, SmsScene.LOGIN, IP));

        assertEquals(AuthErrorCode.SMS_CODE_TOO_FREQUENT.getCode(), ex.getCode());
        verifyNoInteractions(smsSender);
    }

    @Test
    void sendCodeTreatsBlankIpAsUnknown() {
        stubReserve(2L);

        smsCodeService.sendCode(AREA, PHONE, SmsScene.LOGIN, "  ");

        ArgumentCaptor<List<String>> keysCaptor = ArgumentCaptor.forClass(List.class);
        verify(redisTemplate).execute(eq(SmsCodeService.SEND_RESERVE_SCRIPT), keysCaptor.capture(),
                any(String.class), any(String.class), any(String.class), any(String.class),
                any(String.class), any(String.class), any(String.class), any(String.class),
                any(String.class));
        assertEquals("fox:auth:sms:rate:ip:unknown", keysCaptor.getValue().get(3));
    }

    @Test
    void sendCodeRollsBackWhenSenderFails() {
        stubReserve(2L);
        RuntimeException sendError = new RuntimeException("短信发送失败");
        doThrow(sendError).when(smsSender).send(eq(AREA), eq(PHONE), anyString());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> smsCodeService.sendCode(AREA, PHONE, SmsScene.LOGIN, IP));

        assertSame(sendError, ex);
        verify(redisTemplate).execute(eq(SmsCodeService.SEND_ROLLBACK_SCRIPT),
                eq(List.of(LOGIN_CODE_KEY, LOGIN_COOLDOWN_KEY, IP_SEND_KEY, PHONE_SEND_KEY, GLOBAL_SEND_KEY)));
    }

    @Test
    void sendCodeRethrowsSenderErrorWhenRollbackFails() {
        stubReserve(2L);
        RuntimeException sendError = new RuntimeException("短信发送失败");
        doThrow(sendError).when(smsSender).send(eq(AREA), eq(PHONE), anyString());
        when(redisTemplate.execute(eq(SmsCodeService.SEND_ROLLBACK_SCRIPT), anyList()))
                .thenThrow(new RuntimeException("redis 异常"));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> smsCodeService.sendCode(AREA, PHONE, SmsScene.LOGIN, IP));

        assertSame(sendError, ex);
    }

    @Test
    void sendCodePropagatesReservationErrorWithoutCallingSender() {
        RuntimeException redisError = new RuntimeException("redis 异常");
        when(redisTemplate.execute(eq(SmsCodeService.SEND_RESERVE_SCRIPT), anyList(), any(Object[].class)))
                .thenThrow(redisError);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> smsCodeService.sendCode(AREA, PHONE, SmsScene.LOGIN, IP));

        assertSame(redisError, ex);
        verifyNoInteractions(smsSender);
    }

    @Test
    void verifyCodeSucceedsAndConsumesCode() {
        stubVerify(1L);

        smsCodeService.verifyCode(AREA, PHONE, SmsScene.LOGIN, "123456", IP);

        verify(redisTemplate).execute(eq(SmsCodeService.VERIFY_CODE_SCRIPT),
                eq(List.of(LOGIN_CODE_KEY, LOGIN_ATTEMPTS_KEY, IP_VERIFY_FAIL_KEY, PHONE_VERIFY_FAIL_KEY)),
                eq("123456"), eq("300"), eq("5"), eq("20"), eq("600"), eq("20"), eq("86400"));
    }

    @Test
    void verifyCodeUsesSceneInKeys() {
        stubVerify(0L);

        assertThrows(BizException.class,
                () -> smsCodeService.verifyCode(AREA, PHONE, SmsScene.RESET_PASSWORD, "123456", IP));

        ArgumentCaptor<List<String>> keysCaptor = ArgumentCaptor.forClass(List.class);
        verify(redisTemplate).execute(eq(SmsCodeService.VERIFY_CODE_SCRIPT), keysCaptor.capture(),
                eq("123456"), eq("300"), eq("5"), eq("20"), eq("600"), eq("20"), eq("86400"));
        assertEquals(List.of(
                "fox:auth:sms:code:RESET_PASSWORD:+86:13800138000",
                "fox:auth:sms:attempts:RESET_PASSWORD:+86:13800138000",
                IP_VERIFY_FAIL_KEY,
                "fox:auth:sms:verify-fail:phone:RESET_PASSWORD:+86:13800138000"), keysCaptor.getValue());
    }

    @Test
    void verifyCodeMissingThrows() {
        stubVerify(0L);

        BizException ex = assertThrows(BizException.class,
                () -> smsCodeService.verifyCode(AREA, PHONE, SmsScene.LOGIN, "123456", IP));

        assertEquals(AuthErrorCode.SMS_CODE_INVALID.getCode(), ex.getCode());
    }

    @Test
    void verifyCodeReturnsNullAsInvalid() {
        stubVerify(null);

        BizException ex = assertThrows(BizException.class,
                () -> smsCodeService.verifyCode(AREA, PHONE, SmsScene.LOGIN, "123456", IP));

        assertEquals(AuthErrorCode.SMS_CODE_INVALID.getCode(), ex.getCode());
    }

    @Test
    void verifyCodeMismatchThrowsInvalid() {
        stubVerify(-1L);

        BizException ex = assertThrows(BizException.class,
                () -> smsCodeService.verifyCode(AREA, PHONE, SmsScene.LOGIN, "000000", IP));

        assertEquals(AuthErrorCode.SMS_CODE_INVALID.getCode(), ex.getCode());
    }

    @Test
    void verifyCodeRateLimitedThrowsTooFrequent() {
        stubVerify(-2L);

        BizException ex = assertThrows(BizException.class,
                () -> smsCodeService.verifyCode(AREA, PHONE, SmsScene.LOGIN, "000000", IP));

        assertEquals(AuthErrorCode.SMS_CODE_TOO_FREQUENT.getCode(), ex.getCode());
    }
}
