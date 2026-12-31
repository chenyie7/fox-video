package com.chenyie7.fox.service.interaction.service;

import com.chenyie7.fox.framework.concurrent.FoxTaskScheduler;
import com.chenyie7.fox.framework.transaction.TransactionUtils;
import com.chenyie7.fox.framework.util.RedisUtils;
import com.chenyie7.fox.service.interaction.enums.FavoriteTargetTypeEnum;
import com.chenyie7.fox.service.interaction.mapper.FavoriteItemMapper;
import com.chenyie7.fox.service.interaction.model.IdCount;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 收藏数缓存：Redis String，key 为 fox:favorite:count:{targetType}:{targetId}，
 * TTL 为 30 分钟加随机抖动，0 也缓存；写操作事务提交后立即删除缓存，并通过统一任务调度器延迟二次删除缓存，
 * 减少并发回填旧值窗口；Redis 异常只记 warn（不带堆栈）不阻断主流程。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Slf4j
@Component
public class FavoriteCountService {

    public static final String KEY_PREFIX = "fox:favorite:count:";

    public static final Duration BASE_TTL = Duration.ofMinutes(30);

    public static final int JITTER_MAX_SECONDS = 300;

    public static final long DEFAULT_EVICT_RETRY_DELAY_MILLIS = 500L;

    private final RedisUtils redisUtils;

    private final FavoriteItemMapper itemMapper;

    /**
     * 统一任务调度器，用于调度延迟二次删除缓存
     */
    private final FoxTaskScheduler taskScheduler;

    private final long evictRetryDelayMillis;

    public FavoriteCountService(RedisUtils redisUtils, FavoriteItemMapper itemMapper, FoxTaskScheduler taskScheduler) {
        this(redisUtils, itemMapper, taskScheduler, DEFAULT_EVICT_RETRY_DELAY_MILLIS);
    }

    @Autowired
    public FavoriteCountService(RedisUtils redisUtils, FavoriteItemMapper itemMapper, FoxTaskScheduler taskScheduler,
                                @Value("${fox.favorite.count.evict-retry-delay-millis:500}")
                                long evictRetryDelayMillis) {
        this.redisUtils = redisUtils;
        this.itemMapper = itemMapper;
        this.taskScheduler = taskScheduler;
        this.evictRetryDelayMillis = evictRetryDelayMillis;
    }

    /**
     * 读取收藏数；缓存未命中时查库回填，Redis 异常降级为直接查库。
     */
    public long getCount(FavoriteTargetTypeEnum type, Long targetId) {
        if (type == null || targetId == null) {
            return 0L;
        }
        String cacheKey = key(type, targetId);
        Long cached = readCache(cacheKey);
        if (cached != null) {
            return cached;
        }
        long count = itemMapper.countDistinctUsersByTarget(type.getCode(), targetId);
        writeCache(cacheKey, count);
        return count;
    }

    /**
     * 批量读取收藏数；逐项命中缓存，未命中的目标一次查库并分别回填缓存。
     */
    public Map<Long, Long> getCounts(FavoriteTargetTypeEnum type, Collection<Long> targetIds) {
        Map<Long, Long> result = new LinkedHashMap<>();
        if (type == null || targetIds == null || targetIds.isEmpty()) {
            return result;
        }
        List<Long> uniqueIds = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (Long targetId : targetIds) {
            if (targetId != null && seen.add(targetId)) {
                uniqueIds.add(targetId);
            }
        }
        if (uniqueIds.isEmpty()) {
            return result;
        }
        Map<Long, Long> values = new HashMap<>();
        List<Long> misses = new ArrayList<>();
        for (Long targetId : uniqueIds) {
            String cacheKey = key(type, targetId);
            Long parsed = readCache(cacheKey);
            if (parsed != null) {
                values.put(targetId, parsed);
            } else {
                misses.add(targetId);
            }
        }
        if (!misses.isEmpty()) {
            List<IdCount> rows = itemMapper.countDistinctUsersByTargetIds(type.getCode(), misses);
            Map<Long, Long> dbValues = new HashMap<>();
            if (rows != null) {
                for (IdCount row : rows) {
                    if (row != null && row.getId() != null) {
                        dbValues.put(row.getId(), row.getCount() == null ? 0L : row.getCount());
                    }
                }
            }
            for (Long targetId : misses) {
                long count = dbValues.getOrDefault(targetId, 0L);
                values.put(targetId, count);
                writeCache(key(type, targetId), count);
            }
        }
        for (Long targetId : uniqueIds) {
            result.put(targetId, values.getOrDefault(targetId, 0L));
        }
        return result;
    }

    /**
     * 立即删除目标收藏数缓存，Redis 异常只记 warn。
     */
    public void evict(FavoriteTargetTypeEnum type, Long targetId) {
        if (type == null || targetId == null) {
            return;
        }
        String cacheKey = key(type, targetId);
        try {
            redisUtils.delete(cacheKey);
        } catch (RuntimeException ex) {
            log.warn("删除收藏数缓存失败, key={}, error={}", cacheKey, ex.getMessage());
            log.debug("删除收藏数缓存异常详情, key={}", cacheKey, ex);
        }
    }

    /**
     * 事务提交后删除单个目标的收藏数缓存并延迟二次删除；无事务时立即执行。
     */
    public void evictAfterCommit(FavoriteTargetTypeEnum type, Long targetId) {
        if (type == null || targetId == null) {
            return;
        }
        TransactionUtils.afterCommit(() -> {
            evict(type, targetId);
            scheduleDelayedEvict(type, targetId);
        });
    }

    /**
     * 事务提交后删除多个目标的收藏数缓存并延迟二次删除；无事务时立即执行。
     */
    public void evictAfterCommit(FavoriteTargetTypeEnum type, Collection<Long> targetIds) {
        if (type == null || targetIds == null || targetIds.isEmpty()) {
            return;
        }
        List<Long> ids = new ArrayList<>(new LinkedHashSet<>(targetIds));
        ids.remove(null);
        if (ids.isEmpty()) {
            return;
        }
        TransactionUtils.afterCommit(() -> {
            for (Long targetId : ids) {
                evict(type, targetId);
                scheduleDelayedEvict(type, targetId);
            }
        });
    }

    /**
     * 收藏数缓存 key。
     */
    public static String key(FavoriteTargetTypeEnum type, Long targetId) {
        return KEY_PREFIX + type.name() + ":" + targetId;
    }

    private void scheduleDelayedEvict(FavoriteTargetTypeEnum type, Long targetId) {
        if (evictRetryDelayMillis <= 0L) {
            return;
        }
        try {
            taskScheduler.schedule(() -> evict(type, targetId), evictRetryDelayMillis);
        } catch (RuntimeException ex) {
            log.warn("调度收藏数缓存延迟删除失败, targetType={}, targetId={}, error={}",
                    type, targetId, ex.getMessage());
            log.debug("调度收藏数缓存延迟删除异常详情, targetType={}, targetId={}", type, targetId, ex);
        }
    }

    private Long readCache(String cacheKey) {
        try {
            Long cached = redisUtils.get(cacheKey, Long.class);
            if (cached != null && cached < 0) {
                log.warn("收藏数缓存内容非法, key={}, value={}", cacheKey, cached);
                return null;
            }
            return cached;
        } catch (RuntimeException ex) {
            log.warn("读取收藏数缓存失败, key={}, error={}", cacheKey, ex.getMessage());
            log.debug("读取收藏数缓存异常详情, key={}", cacheKey, ex);
            return null;
        }
    }

    private void writeCache(String cacheKey, long value) {
        try {
            int jitterSeconds = ThreadLocalRandom.current().nextInt(JITTER_MAX_SECONDS + 1);
            redisUtils.set(cacheKey, value, BASE_TTL.plusSeconds(jitterSeconds));
        } catch (RuntimeException ex) {
            log.warn("写入收藏数缓存失败, key={}, error={}", cacheKey, ex.getMessage());
            log.debug("写入收藏数缓存异常详情, key={}", cacheKey, ex);
        }
    }
}
