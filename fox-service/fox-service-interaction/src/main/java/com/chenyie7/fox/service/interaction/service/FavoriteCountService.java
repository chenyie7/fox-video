package com.chenyie7.fox.service.interaction.service;

import com.chenyie7.fox.service.interaction.enums.FavoriteTargetType;
import com.chenyie7.fox.service.interaction.mapper.FavoriteItemMapper;
import com.chenyie7.fox.service.interaction.model.IdCount;
import com.chenyie7.fox.service.interaction.support.AfterCommitExecutor;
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
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.stereotype.Component;

/**
 * 收藏数缓存：Redis String，key 为 fox:favorite:count:{targetType}:{targetId}，
 * TTL 为 30 分钟加随机抖动，0 也缓存；写操作事务提交后延迟二次删除缓存，减少并发回填旧值窗口，
 * Redis 异常只记 warn 不阻断主流程。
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

    private final StringRedisTemplate redisTemplate;

    private final FavoriteItemMapper itemMapper;

    private final long evictRetryDelayMillis;

    public FavoriteCountService(StringRedisTemplate redisTemplate, FavoriteItemMapper itemMapper) {
        this(redisTemplate, itemMapper, DEFAULT_EVICT_RETRY_DELAY_MILLIS);
    }

    @Autowired
    public FavoriteCountService(StringRedisTemplate redisTemplate, FavoriteItemMapper itemMapper,
                                @Value("${fox.favorite.count.evict-retry-delay-millis:500}")
                                long evictRetryDelayMillis) {
        this.redisTemplate = redisTemplate;
        this.itemMapper = itemMapper;
        this.evictRetryDelayMillis = evictRetryDelayMillis;
    }

    /**
     * 读取收藏数；缓存未命中时查库回填，Redis 异常降级为直接查库。
     */
    public long getCount(FavoriteTargetType type, Long targetId) {
        if (type == null || targetId == null) {
            return 0L;
        }
        String cacheKey = key(type, targetId);
        String cached = readCache(cacheKey);
        Long parsed = parseCount(cached, cacheKey);
        if (parsed != null) {
            return parsed;
        }
        long count = itemMapper.countDistinctUsersByTarget(type.getCode(), targetId);
        writeCache(cacheKey, String.valueOf(count));
        return count;
    }

    /**
     * 批量读取收藏数；逐项命中缓存，未命中的目标一次查库并分别回填缓存。
     */
    public Map<Long, Long> getCounts(FavoriteTargetType type, Collection<Long> targetIds) {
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
            Long parsed = parseCount(readCache(cacheKey), cacheKey);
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
                writeCache(key(type, targetId), String.valueOf(count));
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
    public void evict(FavoriteTargetType type, Long targetId) {
        if (type == null || targetId == null) {
            return;
        }
        String cacheKey = key(type, targetId);
        try {
            redisTemplate.delete(cacheKey);
        } catch (RuntimeException ex) {
            log.warn("删除收藏数缓存失败, key={}", cacheKey, ex);
        }
    }

    /**
     * 事务提交后删除单个目标的收藏数缓存并延迟二次删除；无事务时立即执行。
     */
    public void evictAfterCommit(FavoriteTargetType type, Long targetId) {
        if (type == null || targetId == null) {
            return;
        }
        AfterCommitExecutor.execute(() -> {
            evict(type, targetId);
            scheduleDelayedEvict(type, targetId);
        });
    }

    /**
     * 事务提交后删除多个目标的收藏数缓存并延迟二次删除；无事务时立即执行。
     */
    public void evictAfterCommit(FavoriteTargetType type, Collection<Long> targetIds) {
        if (type == null || targetIds == null || targetIds.isEmpty()) {
            return;
        }
        List<Long> ids = new ArrayList<>(new LinkedHashSet<>(targetIds));
        ids.remove(null);
        if (ids.isEmpty()) {
            return;
        }
        AfterCommitExecutor.execute(() -> {
            for (Long targetId : ids) {
                evict(type, targetId);
                scheduleDelayedEvict(type, targetId);
            }
        });
    }

    /**
     * 收藏数缓存 key。
     */
    public static String key(FavoriteTargetType type, Long targetId) {
        return KEY_PREFIX + type.name() + ":" + targetId;
    }

    private void scheduleDelayedEvict(FavoriteTargetType type, Long targetId) {
        if (evictRetryDelayMillis <= 0L) {
            return;
        }
        try {
            CompletableFuture.delayedExecutor(evictRetryDelayMillis, TimeUnit.MILLISECONDS)
                    .execute(() -> evict(type, targetId));
        } catch (RuntimeException ex) {
            log.warn("调度收藏数缓存延迟删除失败, targetType={}, targetId={}", type, targetId, ex);
        }
    }

    private String readCache(String cacheKey) {
        try {
            ValueOperations<String, String> operations = redisTemplate.opsForValue();
            if (operations == null) {
                return null;
            }
            return operations.get(cacheKey);
        } catch (RuntimeException ex) {
            log.warn("读取收藏数缓存失败, key={}", cacheKey, ex);
            return null;
        }
    }

    private void writeCache(String cacheKey, String value) {
        try {
            ValueOperations<String, String> operations = redisTemplate.opsForValue();
            if (operations == null) {
                return;
            }
            int jitterSeconds = ThreadLocalRandom.current().nextInt(JITTER_MAX_SECONDS + 1);
            operations.set(cacheKey, value, BASE_TTL.plusSeconds(jitterSeconds));
        } catch (RuntimeException ex) {
            log.warn("写入收藏数缓存失败, key={}", cacheKey, ex);
        }
    }

    private Long parseCount(String cached, String cacheKey) {
        if (cached == null) {
            return null;
        }
        try {
            long value = Long.parseLong(cached);
            return value < 0 ? null : value;
        } catch (NumberFormatException ex) {
            log.warn("收藏数缓存内容非法, key={}, value={}", cacheKey, cached);
            return null;
        }
    }
}
