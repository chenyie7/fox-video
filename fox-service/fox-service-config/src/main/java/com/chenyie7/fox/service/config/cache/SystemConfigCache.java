package com.chenyie7.fox.service.config.cache;

import com.chenyie7.fox.framework.concurrent.FoxTaskScheduler;
import com.chenyie7.fox.framework.transaction.TransactionUtils;
import com.chenyie7.fox.framework.util.RedisUtils;
import java.time.Duration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 系统配置缓存：Redis String，key 为 fox:sys:config:{configKey}，TTL 30 分钟。
 * <p>
 * 读缓存未命中直接查库回填；更新配置在事务提交后删除缓存，并通过统一线程池延迟二次删除，减少并发回填旧值窗口；
 * Redis 异常只记 warn（不带堆栈）不阻断主流程，由调用方降级为直接查库。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
@Slf4j
@Component
public class SystemConfigCache {

    /**
     * 缓存 key 前缀
     */
    public static final String KEY_PREFIX = "fox:sys:config:";

    /**
     * 缓存过期时间
     */
    public static final Duration TTL = Duration.ofMinutes(30);

    /**
     * 延迟二次删除缓存的默认延迟（毫秒）
     */
    public static final long DEFAULT_EVICT_RETRY_DELAY_MILLIS = 500L;

    /**
     * Redis 统一访问入口
     */
    private final RedisUtils redisUtils;

    /**
     * 统一任务调度器，用于调度延迟二次删除缓存
     */
    private final FoxTaskScheduler taskScheduler;

    /**
     * 延迟二次删除缓存的重试延迟（毫秒），不大于 0 时不重试
     */
    private final long evictRetryDelayMillis;

    @Autowired
    public SystemConfigCache(RedisUtils redisUtils, FoxTaskScheduler taskScheduler,
                             @Value("${fox.config.cache.evict-retry-delay-millis:500}")
                             long evictRetryDelayMillis) {
        this.redisUtils = redisUtils;
        this.taskScheduler = taskScheduler;
        this.evictRetryDelayMillis = evictRetryDelayMillis;
    }

    /**
     * 读取配置缓存；未命中或 Redis 异常时返回 null。
     */
    public String get(String configKey) {
        if (configKey == null) {
            return null;
        }
        String cacheKey = key(configKey);
        try {
            return redisUtils.get(cacheKey, String.class);
        } catch (RuntimeException ex) {
            log.warn("读取系统配置缓存失败，降级查库, key={}, error={}", cacheKey, ex.getMessage());
            log.debug("读取系统配置缓存异常详情, key={}", cacheKey, ex);
            return null;
        }
    }

    /**
     * 写入配置缓存并设置 TTL；Redis 异常只记 warn。
     */
    public void put(String configKey, String configValue) {
        if (configKey == null || configValue == null) {
            return;
        }
        String cacheKey = key(configKey);
        try {
            redisUtils.set(cacheKey, configValue, TTL);
        } catch (RuntimeException ex) {
            log.warn("写入系统配置缓存失败, key={}, error={}", cacheKey, ex.getMessage());
            log.debug("写入系统配置缓存异常详情, key={}", cacheKey, ex);
        }
    }

    /**
     * 立即删除配置缓存，Redis 异常只记 warn。
     */
    public void evict(String configKey) {
        if (configKey == null) {
            return;
        }
        String cacheKey = key(configKey);
        try {
            redisUtils.delete(cacheKey);
        } catch (RuntimeException ex) {
            log.warn("删除系统配置缓存失败, key={}, error={}", cacheKey, ex.getMessage());
            log.debug("删除系统配置缓存异常详情, key={}", cacheKey, ex);
        }
    }

    /**
     * 事务提交后删除配置缓存并延迟二次删除；无事务时立即执行。
     */
    public void evictAfterCommit(String configKey) {
        if (configKey == null) {
            return;
        }
        TransactionUtils.afterCommit(() -> {
            evict(configKey);
            scheduleDelayedEvict(configKey);
        });
    }

    /**
     * 系统配置缓存 key。
     */
    public static String key(String configKey) {
        return KEY_PREFIX + configKey;
    }

    private void scheduleDelayedEvict(String configKey) {
        if (evictRetryDelayMillis <= 0L) {
            return;
        }
        try {
            taskScheduler.schedule(() -> evict(configKey), evictRetryDelayMillis);
        } catch (RuntimeException ex) {
            log.warn("调度系统配置缓存延迟删除失败, configKey={}, error={}", configKey, ex.getMessage());
            log.debug("调度系统配置缓存延迟删除异常详情, configKey={}", configKey, ex);
        }
    }
}
