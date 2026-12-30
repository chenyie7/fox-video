package com.chenyie7.fox.service.auth.service;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.framework.util.RedisUtils;
import com.chenyie7.fox.service.auth.enums.SmsSceneEnum;
import com.chenyie7.fox.service.auth.exception.AuthErrorCodeEnum;
import com.chenyie7.fox.service.auth.sms.SmsSender;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

/**
 * 短信验证码服务：生成、发送频控、校验与消费，数据存 Redis。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SmsCodeService {

    static final Duration CODE_TTL = Duration.ofMinutes(5);

    static final Duration SEND_INTERVAL = Duration.ofSeconds(60);

    static final long MAX_VERIFY_FAILURES = 5L;

    static final long MAX_SENDS_PER_IP = 10L;

    static final Duration IP_SEND_WINDOW = Duration.ofHours(1);

    static final long MAX_SENDS_PER_PHONE = 10L;

    static final Duration PHONE_SEND_WINDOW = Duration.ofHours(24);

    /**
     * 全局每小时发送上限，兜底保护短信费用与通道配额，可按业务规模调整。
     */
    static final long MAX_SENDS_GLOBAL = 300L;

    static final Duration GLOBAL_SEND_WINDOW = Duration.ofHours(1);

    static final long MAX_VERIFY_FAILURES_PER_IP = 20L;

    static final Duration IP_VERIFY_FAILURE_WINDOW = Duration.ofMinutes(10);

    static final long MAX_VERIFY_FAILURES_PER_PHONE = 20L;

    static final Duration PHONE_VERIFY_FAILURE_WINDOW = Duration.ofHours(24);

    private static final String KEY_PREFIX = "fox:auth:sms:";

    private static final String UNKNOWN_IP = "unknown";

    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * 原子完成发送前的冷却检查与多维配额占额，并写入验证码：
     * KEYS[1] codeKey、KEYS[2] cooldownKey、KEYS[3] attemptsKey、KEYS[4] ipKey、KEYS[5] phoneDailyKey、KEYS[6] globalKey；
     * ARGV[1] code、ARGV[2] cooldown秒、ARGV[3] codeTtl秒、ARGV[4]/[5] ip上限/窗口秒、
     * ARGV[6]/[7] 手机号日上限/窗口秒、ARGV[8]/[9] 全局上限/窗口秒。
     * 返回 2 表示占额成功，0 表示冷却中，1 表示配额超限。
     */
    static final RedisScript<Long> SEND_RESERVE_SCRIPT = new DefaultRedisScript<>(
            "local function exceeded(key, limit) "
                    + "local current = tonumber(redis.call('get', key) or '0') "
                    + "return current >= tonumber(limit) "
                    + "end "
                    + "local function add(key, ttl) "
                    + "local count = redis.call('incr', key) "
                    + "if count == 1 then redis.call('expire', key, ttl) end "
                    + "end "
                    + "if redis.call('exists', KEYS[2]) == 1 then return 0 end "
                    + "if exceeded(KEYS[6], ARGV[8]) or exceeded(KEYS[4], ARGV[4]) "
                    + "or exceeded(KEYS[5], ARGV[6]) then return 1 end "
                    + "add(KEYS[6], ARGV[9]) "
                    + "add(KEYS[4], ARGV[5]) "
                    + "add(KEYS[5], ARGV[7]) "
                    + "redis.call('set', KEYS[2], '1', 'EX', ARGV[2]) "
                    + "redis.call('set', KEYS[1], ARGV[1], 'EX', ARGV[3]) "
                    + "redis.call('del', KEYS[3]) "
                    + "return 2",
            Long.class);

    /**
     * 原子回滚发送占用的验证码、冷却与各维配额：
     * KEYS[1] codeKey、KEYS[2] cooldownKey、KEYS[3] ipKey、KEYS[4] phoneDailyKey、KEYS[5] globalKey。
     */
    static final RedisScript<Long> SEND_ROLLBACK_SCRIPT = new DefaultRedisScript<>(
            "local function release(key) "
                    + "local current = tonumber(redis.call('get', key) or '0') "
                    + "if current <= 0 then return end "
                    + "current = redis.call('decr', key) "
                    + "if current <= 0 then redis.call('del', key) end "
                    + "end "
                    + "redis.call('del', KEYS[1]) "
                    + "redis.call('del', KEYS[2]) "
                    + "release(KEYS[3]) "
                    + "release(KEYS[4]) "
                    + "release(KEYS[5]) "
                    + "return 1",
            Long.class);

    /**
     * 原子完成验证码比对、失败计数与作废：
     * KEYS[1] codeKey、KEYS[2] attemptsKey（手机号+场景）、KEYS[3] ipVerifyFailKey、KEYS[4] phoneVerifyFailKey；
     * ARGV[1] 待校验验证码、ARGV[2] 单码失败计数TTL秒、ARGV[3] 单码失败上限、
     * ARGV[4]/[5] 单IP失败上限/窗口秒、ARGV[6]/[7] 手机号跨验证码失败上限/窗口秒。
     * 返回 1 校验通过并消费，0 验证码不存在，-1 验证码错误，-2 失败次数超限。
     */
    static final RedisScript<Long> VERIFY_CODE_SCRIPT = new DefaultRedisScript<>(
            "local function failures(key) "
                    + "return tonumber(redis.call('get', key) or '0') "
                    + "end "
                    + "if failures(KEYS[3]) >= tonumber(ARGV[4]) "
                    + "or failures(KEYS[4]) >= tonumber(ARGV[6]) then return -2 end "
                    + "local stored = redis.call('get', KEYS[1]) "
                    + "if not stored then return 0 end "
                    + "if stored == ARGV[1] then "
                    + "redis.call('del', KEYS[1]) "
                    + "redis.call('del', KEYS[2]) "
                    + "return 1 "
                    + "end "
                    + "local phoneFailures = redis.call('incr', KEYS[2]) "
                    + "redis.call('expire', KEYS[2], ARGV[2]) "
                    + "redis.call('incr', KEYS[3]) "
                    + "redis.call('expire', KEYS[3], ARGV[5]) "
                    + "redis.call('incr', KEYS[4]) "
                    + "redis.call('expire', KEYS[4], ARGV[7]) "
                    + "if phoneFailures >= tonumber(ARGV[3]) then "
                    + "redis.call('del', KEYS[1]) "
                    + "redis.call('del', KEYS[2]) "
                    + "end "
                    + "return -1",
            Long.class);

    private final RedisUtils redisUtils;

    private final SmsSender smsSender;

    /**
     * 发送验证码。冷却与 IP、手机号日、全局配额在同一 Lua 脚本内原子校验并占额，并发请求只有一个能发出。
     */
    public void sendCode(String areaCode, String phone, SmsSceneEnum scene, String clientIp) {
        String code = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
        String codeKey = codeKey(scene, areaCode, phone);
        String cooldownKey = cooldownKey(scene, areaCode, phone);
        String ipSendKey = ipSendKey(clientIp);
        String phoneDailyKey = phoneDailySendKey(areaCode, phone);
        String globalKey = globalSendKey();
        Long reserved = redisUtils.execute(SEND_RESERVE_SCRIPT,
                List.of(codeKey, cooldownKey, attemptsKey(scene, areaCode, phone),
                        ipSendKey, phoneDailyKey, globalKey),
                code,
                String.valueOf(SEND_INTERVAL.toSeconds()),
                String.valueOf(CODE_TTL.toSeconds()),
                String.valueOf(MAX_SENDS_PER_IP),
                String.valueOf(IP_SEND_WINDOW.toSeconds()),
                String.valueOf(MAX_SENDS_PER_PHONE),
                String.valueOf(PHONE_SEND_WINDOW.toSeconds()),
                String.valueOf(MAX_SENDS_GLOBAL),
                String.valueOf(GLOBAL_SEND_WINDOW.toSeconds()));
        if (reserved == null || reserved != 2L) {
            throw new BizException(AuthErrorCodeEnum.SMS_CODE_TOO_FREQUENT);
        }
        try {
            smsSender.send(areaCode, phone, code);
        } catch (RuntimeException ex) {
            rollbackSend(codeKey, cooldownKey, ipSendKey, phoneDailyKey, globalKey);
            throw ex;
        }
    }

    /**
     * 发送失败时原子回滚验证码、冷却与各维配额占用，避免失败请求消耗额度或让用户被冷却阻塞。
     */
    private void rollbackSend(String codeKey, String cooldownKey, String ipKey,
                              String phoneDailyKey, String globalKey) {
        try {
            redisUtils.execute(SEND_ROLLBACK_SCRIPT,
                    List.of(codeKey, cooldownKey, ipKey, phoneDailyKey, globalKey));
        } catch (RuntimeException cleanupError) {
            log.warn("验证码发送失败后回滚配额失败, cooldownKey={}", cooldownKey, cleanupError);
        }
    }

    /**
     * 校验验证码；比对、失败计数与达上限作废在单一脚本内原子完成，并限制单 IP 与单手机号的失败次数。
     */
    public void verifyCode(String areaCode, String phone, SmsSceneEnum scene, String code, String clientIp) {
        Long result = redisUtils.execute(VERIFY_CODE_SCRIPT,
                List.of(codeKey(scene, areaCode, phone),
                        attemptsKey(scene, areaCode, phone),
                        ipVerifyFailuresKey(clientIp),
                        phoneVerifyFailuresKey(scene, areaCode, phone)),
                code,
                String.valueOf(CODE_TTL.toSeconds()),
                String.valueOf(MAX_VERIFY_FAILURES),
                String.valueOf(MAX_VERIFY_FAILURES_PER_IP),
                String.valueOf(IP_VERIFY_FAILURE_WINDOW.toSeconds()),
                String.valueOf(MAX_VERIFY_FAILURES_PER_PHONE),
                String.valueOf(PHONE_VERIFY_FAILURE_WINDOW.toSeconds()));
        if (result == null || result == 0L) {
            throw new BizException(AuthErrorCodeEnum.SMS_CODE_INVALID);
        }
        if (result == -2L) {
            throw new BizException(AuthErrorCodeEnum.SMS_CODE_TOO_FREQUENT);
        }
        if (result != 1L) {
            throw new BizException(AuthErrorCodeEnum.SMS_CODE_INVALID);
        }
    }

    private static String normalizeIp(String clientIp) {
        if (clientIp == null || clientIp.isBlank()) {
            return UNKNOWN_IP;
        }
        return clientIp.trim();
    }

    static String codeKey(SmsSceneEnum scene, String areaCode, String phone) {
        return KEY_PREFIX + "code:" + scene.name() + ":" + areaCode + ":" + phone;
    }

    static String cooldownKey(SmsSceneEnum scene, String areaCode, String phone) {
        return KEY_PREFIX + "cooldown:" + scene.name() + ":" + areaCode + ":" + phone;
    }

    static String attemptsKey(SmsSceneEnum scene, String areaCode, String phone) {
        return KEY_PREFIX + "attempts:" + scene.name() + ":" + areaCode + ":" + phone;
    }

    static String ipSendKey(String clientIp) {
        return KEY_PREFIX + "rate:ip:" + normalizeIp(clientIp);
    }

    static String phoneDailySendKey(String areaCode, String phone) {
        return KEY_PREFIX + "rate:phone:" + areaCode + ":" + phone;
    }

    static String globalSendKey() {
        return KEY_PREFIX + "rate:global";
    }

    static String ipVerifyFailuresKey(String clientIp) {
        return KEY_PREFIX + "verify-fail:ip:" + normalizeIp(clientIp);
    }

    static String phoneVerifyFailuresKey(SmsSceneEnum scene, String areaCode, String phone) {
        return KEY_PREFIX + "verify-fail:phone:" + scene.name() + ":" + areaCode + ":" + phone;
    }
}
