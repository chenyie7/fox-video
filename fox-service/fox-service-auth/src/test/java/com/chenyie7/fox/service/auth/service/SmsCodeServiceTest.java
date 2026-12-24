package com.chenyie7.fox.service.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.service.auth.enums.SmsScene;
import com.chenyie7.fox.service.auth.exception.AuthErrorCode;
import com.chenyie7.fox.service.auth.sms.SmsSender;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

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

    @Test
    void sendCodeStoresCodeAndCooldownAndCallsSender() {
        when(redisTemplate.hasKey("fox:auth:sms:cooldown:LOGIN:+86:13800138000")).thenReturn(false);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        smsCodeService.sendCode(AREA, PHONE, SmsScene.LOGIN);
        ArgumentCaptor<String> codeCaptor = ArgumentCaptor.forClass(String.class);
        verify(valueOps).set(eq("fox:auth:sms:code:LOGIN:+86:13800138000"), codeCaptor.capture(), eq(Duration.ofMinutes(5)));
        assertTrue(codeCaptor.getValue().matches("\\d{6}"));
        verify(valueOps).set("fox:auth:sms:cooldown:LOGIN:+86:13800138000", "1", Duration.ofSeconds(60));
        verify(smsSender).send(AREA, PHONE, codeCaptor.getValue());
    }

    @Test
    void sendCodeRejectsWithinCooldown() {
        when(redisTemplate.hasKey("fox:auth:sms:cooldown:LOGIN:+86:13800138000")).thenReturn(true);
        BizException ex = assertThrows(BizException.class, () -> smsCodeService.sendCode(AREA, PHONE, SmsScene.LOGIN));
        assertEquals(AuthErrorCode.SMS_CODE_TOO_FREQUENT.getCode(), ex.getCode());
        verifyNoInteractions(smsSender);
    }

    @Test
    void verifyCodeSucceedsAndConsumesCode() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get("fox:auth:sms:code:LOGIN:+86:13800138000")).thenReturn("123456");
        smsCodeService.verifyCode(AREA, PHONE, SmsScene.LOGIN, "123456");
        verify(redisTemplate).delete("fox:auth:sms:code:LOGIN:+86:13800138000");
        verify(redisTemplate).delete("fox:auth:sms:attempts:LOGIN:+86:13800138000");
    }

    @Test
    void verifyCodeUsesSceneInKey() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get("fox:auth:sms:code:RESET_PASSWORD:+86:13800138000")).thenReturn(null);
        assertThrows(BizException.class, () -> smsCodeService.verifyCode(AREA, PHONE, SmsScene.RESET_PASSWORD, "123456"));
        verify(valueOps).get("fox:auth:sms:code:RESET_PASSWORD:+86:13800138000");
    }

    @Test
    void verifyCodeMissingThrows() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get("fox:auth:sms:code:LOGIN:+86:13800138000")).thenReturn(null);
        BizException ex = assertThrows(BizException.class, () -> smsCodeService.verifyCode(AREA, PHONE, SmsScene.LOGIN, "123456"));
        assertEquals(AuthErrorCode.SMS_CODE_INVALID.getCode(), ex.getCode());
    }

    @Test
    void verifyCodeMismatchIncrementsAttempts() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get("fox:auth:sms:code:LOGIN:+86:13800138000")).thenReturn("123456");
        when(valueOps.increment("fox:auth:sms:attempts:LOGIN:+86:13800138000")).thenReturn(1L);
        assertThrows(BizException.class, () -> smsCodeService.verifyCode(AREA, PHONE, SmsScene.LOGIN, "000000"));
        verify(redisTemplate, never()).delete("fox:auth:sms:code:LOGIN:+86:13800138000");
    }

    @Test
    void verifyCodeDeletesCodeOnFifthFailure() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.get("fox:auth:sms:code:LOGIN:+86:13800138000")).thenReturn("123456");
        when(valueOps.increment("fox:auth:sms:attempts:LOGIN:+86:13800138000")).thenReturn(5L);
        assertThrows(BizException.class, () -> smsCodeService.verifyCode(AREA, PHONE, SmsScene.LOGIN, "000000"));
        verify(redisTemplate).delete("fox:auth:sms:code:LOGIN:+86:13800138000");
    }
}
