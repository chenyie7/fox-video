package com.chenyie7.fox.service.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isA;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.service.auth.enums.SmsScene;
import com.chenyie7.fox.service.auth.exception.AuthErrorCode;
import com.chenyie7.fox.service.auth.sms.SmsSender;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;

@ExtendWith(MockitoExtension.class)
class SmsCodeServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ValueOperations<String, String> valueOps;
    @Mock
    private SmsSender smsSender;
    @InjectMocks
    private SmsCodeService smsCodeService;

    private static final String AREA = "+86";
    private static final String PHONE = "13800138000";
    private static final String LOGIN_CODE_KEY = "fox:auth:sms:code:LOGIN:+86:13800138000";
    private static final String LOGIN_COOLDOWN_KEY = "fox:auth:sms:cooldown:LOGIN:+86:13800138000";
    private static final String LOGIN_ATTEMPTS_KEY = "fox:auth:sms:attempts:LOGIN:+86:13800138000";

    @SuppressWarnings("unchecked")
    private void stubCompareAndDelete(Long result) {
        when(redisTemplate.execute(any(RedisScript.class), anyList(), any()))
                .thenReturn(result);
    }

    @Test
    void sendCodeStoresCodeAndCooldownAndCallsSender() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(LOGIN_COOLDOWN_KEY, "1", Duration.ofSeconds(60))).thenReturn(true);
        smsCodeService.sendCode(AREA, PHONE, SmsScene.LOGIN);
        ArgumentCaptor<String> codeCaptor = ArgumentCaptor.forClass(String.class);
        verify(valueOps).set(eq(LOGIN_CODE_KEY), codeCaptor.capture(), eq(Duration.ofMinutes(5)));
        assertTrue(codeCaptor.getValue().matches("\\d{6}"));
        verify(smsSender).send(AREA, PHONE, codeCaptor.getValue());
    }

    @Test
    void sendCodeRejectsWithinCooldown() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(LOGIN_COOLDOWN_KEY, "1", Duration.ofSeconds(60))).thenReturn(false);
        BizException ex = assertThrows(BizException.class, () -> smsCodeService.sendCode(AREA, PHONE, SmsScene.LOGIN));
        assertEquals(AuthErrorCode.SMS_CODE_TOO_FREQUENT.getCode(), ex.getCode());
        verify(valueOps, never()).set(any(String.class), any(String.class), any(Duration.class));
        verifyNoInteractions(smsSender);
    }

    @Test
    void verifyCodeSucceedsAndConsumesCode() {
        stubCompareAndDelete(1L);
        smsCodeService.verifyCode(AREA, PHONE, SmsScene.LOGIN, "123456");
        verify(redisTemplate).execute(isA(RedisScript.class), eq(List.of(LOGIN_CODE_KEY)), eq("123456"));
        verify(redisTemplate).delete(LOGIN_ATTEMPTS_KEY);
    }

    @Test
    void verifyCodeUsesSceneInKey() {
        stubCompareAndDelete(0L);
        assertThrows(BizException.class, () -> smsCodeService.verifyCode(AREA, PHONE, SmsScene.RESET_PASSWORD, "123456"));
        ArgumentCaptor<List<String>> keysCaptor = ArgumentCaptor.forClass(List.class);
        verify(redisTemplate).execute(isA(RedisScript.class), keysCaptor.capture(), eq("123456"));
        assertEquals(List.of("fox:auth:sms:code:RESET_PASSWORD:+86:13800138000"), keysCaptor.getValue());
    }

    @Test
    void verifyCodeMissingThrows() {
        stubCompareAndDelete(0L);
        BizException ex = assertThrows(BizException.class, () -> smsCodeService.verifyCode(AREA, PHONE, SmsScene.LOGIN, "123456"));
        assertEquals(AuthErrorCode.SMS_CODE_INVALID.getCode(), ex.getCode());
    }

    @Test
    void verifyCodeMismatchIncrementsAttempts() {
        stubCompareAndDelete(-1L);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.increment(LOGIN_ATTEMPTS_KEY)).thenReturn(1L);
        assertThrows(BizException.class, () -> smsCodeService.verifyCode(AREA, PHONE, SmsScene.LOGIN, "000000"));
        verify(valueOps).increment(LOGIN_ATTEMPTS_KEY);
        verify(redisTemplate, never()).delete(LOGIN_CODE_KEY);
    }

    @Test
    void verifyCodeDeletesCodeOnFifthFailure() {
        stubCompareAndDelete(-1L);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.increment(LOGIN_ATTEMPTS_KEY)).thenReturn(5L);
        assertThrows(BizException.class, () -> smsCodeService.verifyCode(AREA, PHONE, SmsScene.LOGIN, "000000"));
        verify(redisTemplate).delete(LOGIN_CODE_KEY);
        verify(redisTemplate).delete(LOGIN_ATTEMPTS_KEY);
    }
}
