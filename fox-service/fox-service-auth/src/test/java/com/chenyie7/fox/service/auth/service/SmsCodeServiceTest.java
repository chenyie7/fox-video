package com.chenyie7.fox.service.auth.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.framework.util.RedisUtils;
import com.chenyie7.fox.service.auth.enums.SmsSceneEnum;
import com.chenyie7.fox.service.auth.exception.AuthErrorCodeEnum;
import com.chenyie7.fox.service.auth.sms.SmsSender;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SmsCodeServiceTest {

    private static final String AREA = "+86";
    private static final String PHONE = "13800138000";
    private static final String IP = "203.0.113.7";
    private static final String LOGIN_CODE_KEY = "fox:auth:sms:code:LOGIN:+86:13800138000";
    private static final String LOGIN_ATTEMPTS_KEY = "fox:auth:sms:attempts:LOGIN:+86:13800138000";
    private static final String IP_VERIFY_FAIL_KEY = "fox:auth:sms:verify-fail:ip:" + IP;

    @Mock
    private RedisUtils redisUtils;

    @Mock
    private SmsSender smsSender;

    private SmsCodeService smsCodeService;

    @BeforeEach
    void setUp() {
        smsCodeService = new SmsCodeService(redisUtils, smsSender);
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldSendSixDigitCodeStoredInRedisWhenReservationSucceeds() {
        stubReserve(2L);

        smsCodeService.sendCode(AREA, PHONE, SmsSceneEnum.LOGIN, IP);

        ArgumentCaptor<Object> codeCaptor = ArgumentCaptor.forClass(Object.class);
        verify(redisUtils).execute(eq(SmsCodeService.SEND_RESERVE_SCRIPT), anyList(),
                codeCaptor.capture(), any(), any(), any(), any(), any(), any(), any(), any());
        String code = (String) codeCaptor.getValue();
        assertTrue(code.matches("\\d{6}"), code);
        ArgumentCaptor<String> sentCodeCaptor = ArgumentCaptor.forClass(String.class);
        verify(smsSender).send(eq(AREA), eq(PHONE), sentCodeCaptor.capture());
        assertEquals(code, sentCodeCaptor.getValue());
        verify(redisUtils, never()).execute(eq(SmsCodeService.SEND_ROLLBACK_SCRIPT), anyList());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, 1L})
    void shouldThrowTooFrequentWhenReservationNotGranted(Long reserved) {
        stubReserve(reserved);

        BizException ex = assertThrows(BizException.class,
                () -> smsCodeService.sendCode(AREA, PHONE, SmsSceneEnum.LOGIN, IP));

        assertEquals(AuthErrorCodeEnum.SMS_CODE_TOO_FREQUENT.getCode(), ex.getCode());
        verifyNoInteractions(smsSender);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    @SuppressWarnings("unchecked")
    void shouldUseUnknownIpQuotaKeyWhenClientIpBlank(String clientIp) {
        stubReserve(2L);

        smsCodeService.sendCode(AREA, PHONE, SmsSceneEnum.LOGIN, clientIp);

        ArgumentCaptor<List<String>> keysCaptor = ArgumentCaptor.forClass(List.class);
        verify(redisUtils).execute(eq(SmsCodeService.SEND_RESERVE_SCRIPT), keysCaptor.capture(),
                any(), any(), any(), any(), any(), any(), any(), any(), any());
        assertEquals("fox:auth:sms:rate:ip:unknown", keysCaptor.getValue().get(3));
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldTrimClientIpWhenSendingCode() {
        stubReserve(2L);

        smsCodeService.sendCode(AREA, PHONE, SmsSceneEnum.LOGIN, "  " + IP + "  ");

        ArgumentCaptor<List<String>> keysCaptor = ArgumentCaptor.forClass(List.class);
        verify(redisUtils).execute(eq(SmsCodeService.SEND_RESERVE_SCRIPT), keysCaptor.capture(),
                any(), any(), any(), any(), any(), any(), any(), any(), any());
        assertEquals("fox:auth:sms:rate:ip:" + IP, keysCaptor.getValue().get(3));
    }

    @Test
    void shouldRollbackReservedQuotaWhenSmsSenderFails() {
        stubReserve(2L);
        RuntimeException sendError = new RuntimeException("短信发送失败");
        doThrow(sendError).when(smsSender).send(eq(AREA), eq(PHONE), any(String.class));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> smsCodeService.sendCode(AREA, PHONE, SmsSceneEnum.LOGIN, IP));

        assertSame(sendError, ex);
        verify(redisUtils).execute(eq(SmsCodeService.SEND_ROLLBACK_SCRIPT), anyList());
    }

    @Test
    void shouldKeepSenderErrorWhenRollbackFails() {
        stubReserve(2L);
        RuntimeException sendError = new RuntimeException("短信发送失败");
        doThrow(sendError).when(smsSender).send(eq(AREA), eq(PHONE), any(String.class));
        when(redisUtils.execute(eq(SmsCodeService.SEND_ROLLBACK_SCRIPT), anyList()))
                .thenThrow(new RuntimeException("redis 异常"));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> smsCodeService.sendCode(AREA, PHONE, SmsSceneEnum.LOGIN, IP));

        assertSame(sendError, ex);
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldPropagateReservationErrorWithoutCallingSenderWhenRedisFails() {
        RuntimeException redisError = new RuntimeException("redis 异常");
        when(redisUtils.execute(eq(SmsCodeService.SEND_RESERVE_SCRIPT), anyList(), any(Object[].class)))
                .thenThrow(redisError);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> smsCodeService.sendCode(AREA, PHONE, SmsSceneEnum.LOGIN, IP));

        assertSame(redisError, ex);
        verifyNoInteractions(smsSender);
    }

    @Test
    void shouldConsumeCodeWhenVerificationSucceeds() {
        stubVerify(1L);

        assertDoesNotThrow(() -> smsCodeService.verifyCode(AREA, PHONE, SmsSceneEnum.LOGIN, "123456", IP));

        verify(redisUtils).execute(eq(SmsCodeService.VERIFY_CODE_SCRIPT), anyList(),
                eq("123456"), any(), any(), any(), any(), any(), any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldUseSceneScopedKeysWhenVerifyingCode() {
        stubVerify(0L);

        assertThrows(BizException.class,
                () -> smsCodeService.verifyCode(AREA, PHONE, SmsSceneEnum.RESET_PASSWORD, "123456", IP));

        ArgumentCaptor<List<String>> keysCaptor = ArgumentCaptor.forClass(List.class);
        verify(redisUtils).execute(eq(SmsCodeService.VERIFY_CODE_SCRIPT), keysCaptor.capture(),
                eq("123456"), any(), any(), any(), any(), any(), any());
        assertEquals(List.of(
                "fox:auth:sms:code:RESET_PASSWORD:+86:13800138000",
                "fox:auth:sms:attempts:RESET_PASSWORD:+86:13800138000",
                IP_VERIFY_FAIL_KEY,
                "fox:auth:sms:verify-fail:phone:RESET_PASSWORD:+86:13800138000"), keysCaptor.getValue());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L})
    void shouldThrowInvalidWhenCodeMissing(Long scriptResult) {
        stubVerify(scriptResult);

        BizException ex = assertThrows(BizException.class,
                () -> smsCodeService.verifyCode(AREA, PHONE, SmsSceneEnum.LOGIN, "123456", IP));

        assertEquals(AuthErrorCodeEnum.SMS_CODE_INVALID.getCode(), ex.getCode());
    }

    @Test
    void shouldThrowInvalidWhenCodeMismatch() {
        stubVerify(-1L);

        BizException ex = assertThrows(BizException.class,
                () -> smsCodeService.verifyCode(AREA, PHONE, SmsSceneEnum.LOGIN, "000000", IP));

        assertEquals(AuthErrorCodeEnum.SMS_CODE_INVALID.getCode(), ex.getCode());
    }

    @Test
    void shouldThrowTooFrequentWhenVerifyFailuresExceedLimit() {
        stubVerify(-2L);

        BizException ex = assertThrows(BizException.class,
                () -> smsCodeService.verifyCode(AREA, PHONE, SmsSceneEnum.LOGIN, "000000", IP));

        assertEquals(AuthErrorCodeEnum.SMS_CODE_TOO_FREQUENT.getCode(), ex.getCode());
    }

    @SuppressWarnings("unchecked")
    private void stubReserve(Long result) {
        when(redisUtils.execute(eq(SmsCodeService.SEND_RESERVE_SCRIPT), anyList(), any(Object[].class)))
                .thenReturn(result);
    }

    @SuppressWarnings("unchecked")
    private void stubVerify(Long result) {
        when(redisUtils.execute(eq(SmsCodeService.VERIFY_CODE_SCRIPT), anyList(), any(Object[].class)))
                .thenReturn(result);
    }
}
