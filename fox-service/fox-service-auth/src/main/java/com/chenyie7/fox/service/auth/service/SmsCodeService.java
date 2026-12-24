package com.chenyie7.fox.service.auth.service;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.service.auth.enums.SmsScene;
import com.chenyie7.fox.service.auth.exception.AuthErrorCode;
import com.chenyie7.fox.service.auth.sms.SmsSender;
import java.security.SecureRandom;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.stereotype.Service;

/**
 * 短信验证码服务：生成、发送频控、校验与消费，数据存 Redis。
 */
@Service
@RequiredArgsConstructor
public class SmsCodeService {

    static final Duration CODE_TTL = Duration.ofMinutes(5);

    static final Duration SEND_INTERVAL = Duration.ofSeconds(60);

    static final long MAX_VERIFY_FAILURES = 5L;

    private static final String KEY_PREFIX = "fox:auth:sms:";

    private static final SecureRandom RANDOM = new SecureRandom();

    private final StringRedisTemplate redisTemplate;

    private final SmsSender smsSender;

    /**
     * 发送验证码。
     */
    public void sendCode(String areaCode, String phone, SmsScene scene) {
        String cooldownKey = cooldownKey(scene, areaCode, phone);
        if (Boolean.TRUE.equals(redisTemplate.hasKey(cooldownKey))) {
            throw new BizException(AuthErrorCode.SMS_CODE_TOO_FREQUENT);
        }
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        ValueOperations<String, String> valueOps = redisTemplate.opsForValue();
        valueOps.set(codeKey(scene, areaCode, phone), code, CODE_TTL);
        valueOps.set(cooldownKey, "1", SEND_INTERVAL);
        redisTemplate.delete(attemptsKey(scene, areaCode, phone));
        smsSender.send(areaCode, phone, code);
    }

    /**
     * 校验验证码；校验通过后立即消费，失败达到上限后作废当前验证码。
     */
    public void verifyCode(String areaCode, String phone, SmsScene scene, String code) {
        String codeKey = codeKey(scene, areaCode, phone);
        ValueOperations<String, String> valueOps = redisTemplate.opsForValue();
        String stored = valueOps.get(codeKey);
        if (stored == null) {
            throw new BizException(AuthErrorCode.SMS_CODE_INVALID);
        }
        if (!stored.equals(code)) {
            String attemptsKey = attemptsKey(scene, areaCode, phone);
            Long failures = valueOps.increment(attemptsKey);
            redisTemplate.expire(attemptsKey, CODE_TTL);
            if (failures != null && failures >= MAX_VERIFY_FAILURES) {
                redisTemplate.delete(codeKey);
                redisTemplate.delete(attemptsKey);
            }
            throw new BizException(AuthErrorCode.SMS_CODE_INVALID);
        }
        redisTemplate.delete(codeKey);
        redisTemplate.delete(attemptsKey(scene, areaCode, phone));
    }

    static String codeKey(SmsScene scene, String areaCode, String phone) {
        return KEY_PREFIX + "code:" + scene.name() + ":" + areaCode + ":" + phone;
    }

    static String cooldownKey(SmsScene scene, String areaCode, String phone) {
        return KEY_PREFIX + "cooldown:" + scene.name() + ":" + areaCode + ":" + phone;
    }

    static String attemptsKey(SmsScene scene, String areaCode, String phone) {
        return KEY_PREFIX + "attempts:" + scene.name() + ":" + areaCode + ":" + phone;
    }
}
