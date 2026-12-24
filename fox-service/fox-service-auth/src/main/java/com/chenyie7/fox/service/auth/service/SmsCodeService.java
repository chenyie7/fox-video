package com.chenyie7.fox.service.auth.service;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.service.auth.enums.SmsScene;
import com.chenyie7.fox.service.auth.exception.AuthErrorCode;
import com.chenyie7.fox.service.auth.sms.SmsSender;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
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

    /**
     * 原子地比较并删除验证码：返回 1 表示校验通过并已删除，0 表示不存在，-1 表示不匹配。
     */
    private static final RedisScript<Long> COMPARE_AND_DELETE_SCRIPT = new DefaultRedisScript<>(
            "local v = redis.call('get', KEYS[1]) "
                    + "if not v then return 0 end "
                    + "if v == ARGV[1] then redis.call('del', KEYS[1]) return 1 end "
                    + "return -1",
            Long.class);

    private final StringRedisTemplate redisTemplate;

    private final SmsSender smsSender;

    /**
     * 发送验证码。冷却 key 用 SETNX 原子抢占，并发请求只有一个能发出。
     */
    public void sendCode(String areaCode, String phone, SmsScene scene) {
        String cooldownKey = cooldownKey(scene, areaCode, phone);
        ValueOperations<String, String> valueOps = redisTemplate.opsForValue();
        Boolean acquired = valueOps.setIfAbsent(cooldownKey, "1", SEND_INTERVAL);
        if (!Boolean.TRUE.equals(acquired)) {
            throw new BizException(AuthErrorCode.SMS_CODE_TOO_FREQUENT);
        }
        String code = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
        valueOps.set(codeKey(scene, areaCode, phone), code, CODE_TTL);
        redisTemplate.delete(attemptsKey(scene, areaCode, phone));
        smsSender.send(areaCode, phone, code);
    }

    /**
     * 校验验证码；校验通过后由 Lua 脚本原子消费，失败达到上限后作废当前验证码。
     */
    public void verifyCode(String areaCode, String phone, SmsScene scene, String code) {
        String codeKey = codeKey(scene, areaCode, phone);
        Long result = redisTemplate.execute(COMPARE_AND_DELETE_SCRIPT, List.of(codeKey), code);
        if (result == null || result == 0L) {
            throw new BizException(AuthErrorCode.SMS_CODE_INVALID);
        }
        if (result == -1L) {
            String attemptsKey = attemptsKey(scene, areaCode, phone);
            Long failures = redisTemplate.opsForValue().increment(attemptsKey);
            redisTemplate.expire(attemptsKey, CODE_TTL);
            if (failures != null && failures >= MAX_VERIFY_FAILURES) {
                redisTemplate.delete(codeKey);
                redisTemplate.delete(attemptsKey);
            }
            throw new BizException(AuthErrorCode.SMS_CODE_INVALID);
        }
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
