package com.chenyie7.fox.service.interaction.like.cache;

import com.chenyie7.fox.service.interaction.like.constant.LikeTargetType;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

/**
 * 点赞缓存：数据库为准，Redis 只做加速，缓存异常不阻断主流程。
 * <ul>
 *     <li>点赞数：{@code fox:like:count:{type}:{targetId}}，TTL 30 分钟 + 随机抖动</li>
 *     <li>用户已赞集合：{@code fox:like:user:{userId}:{type}}，TTL 24 小时 + 随机抖动，
 *     空集合写入哨兵成员 {@code 0} 防止穿透</li>
 * </ul>
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LikeCache {

    public static final String COUNT_KEY_PREFIX = "fox:like:count:";

    public static final String USER_KEY_PREFIX = "fox:like:user:";

    public static final String EMPTY_SENTINEL = "0";

    static final Duration COUNT_TTL = Duration.ofMinutes(30);

    static final long COUNT_TTL_JITTER_SECONDS = 300L;

    static final Duration USER_TTL = Duration.ofHours(24);

    static final long USER_TTL_JITTER_SECONDS = 3600L;

    /**
     * 仅当点赞数 key 已存在时原子自增；不存在时不创建，下次读回源数据库。
     * KEYS[1] 点赞数 key，ARGV[1] 增量（+1/-1）。
     */
    static final RedisScript<Long> INCREMENT_IF_PRESENT_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('exists', KEYS[1]) == 1 then "
                    + "return redis.call('incrby', KEYS[1], ARGV[1]) "
                    + "end "
                    + "return nil",
            Long.class);

    /**
     * 仅当用户已赞集合 key 已存在时加入成员，避免在缓存未预热时写出不完整的集合。
     * KEYS[1] 已赞集合 key，ARGV[1] targetId。
     */
    static final RedisScript<Long> ADD_LIKED_IF_PRESENT_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('exists', KEYS[1]) == 1 then "
                    + "return redis.call('sadd', KEYS[1], ARGV[1]) "
                    + "end "
                    + "return 0",
            Long.class);

    /**
     * 原子回填用户已赞集合：覆盖旧集合、写入全部成员并设置毫秒级过期时间，
     * 避免 SADD 与 EXPIRE 分开执行时异常退出留下永不过期的 key。
     * KEYS[1] 已赞集合 key，ARGV[1] 过期毫秒数，ARGV[2..] 成员（空集合时传哨兵 0）。
     */
    static final RedisScript<Long> PUT_LIKED_SCRIPT = new DefaultRedisScript<>(
            "redis.call('del', KEYS[1]) "
                    + "for i = 2, #ARGV do redis.call('sadd', KEYS[1], ARGV[i]) end "
                    + "return redis.call('pexpire', KEYS[1], ARGV[1])",
            Long.class);

    private final StringRedisTemplate redisTemplate;

    /**
     * 读取点赞数缓存，未命中或异常时返回 null。
     */
    public Long getCount(LikeTargetType type, Long targetId) {
        String key = countKey(type, targetId);
        String value;
        try {
            value = redisTemplate.opsForValue().get(key);
        } catch (RuntimeException ex) {
            log.warn("读取点赞数缓存失败，降级查库, key={}", key, ex);
            deleteQuietly(key);
            return null;
        }
        if (value == null) {
            return null;
        }
        try {
            long count = Long.parseLong(value);
            if (count < 0L) {
                log.warn("点赞数缓存内容为负数，删除缓存, key={}, value={}", key, value);
                deleteQuietly(key);
                return null;
            }
            return count;
        } catch (NumberFormatException ex) {
            log.warn("点赞数缓存内容非法，删除缓存, key={}, value={}", key, value);
            deleteQuietly(key);
            return null;
        }
    }

    /**
     * 回填点赞数缓存并设置带抖动的 TTL。
     */
    public void putCount(LikeTargetType type, Long targetId, long likeCount) {
        String key = countKey(type, targetId);
        try {
            redisTemplate.opsForValue().set(key, Long.toString(likeCount), countTtl());
        } catch (RuntimeException ex) {
            log.warn("回填点赞数缓存失败, key={}", key, ex);
            deleteQuietly(key);
        }
    }

    /**
     * 点赞数缓存存在时原子增减；不存在时不创建。
     */
    public void incrementCountIfPresent(LikeTargetType type, Long targetId, long delta) {
        String key = countKey(type, targetId);
        try {
            redisTemplate.execute(INCREMENT_IF_PRESENT_SCRIPT,
                    Collections.singletonList(key), String.valueOf(delta));
        } catch (RuntimeException ex) {
            log.warn("更新点赞数缓存失败, key={}, delta={}", key, delta, ex);
            deleteQuietly(key);
        }
    }

    /**
     * 查询单个目标是否已赞；未命中或异常时返回 null（由调用方回源）。
     */
    public Boolean findLiked(Long userId, LikeTargetType type, Long targetId) {
        String key = userKey(userId, type);
        try {
            Boolean member = redisTemplate.opsForSet().isMember(key, String.valueOf(targetId));
            if (Boolean.TRUE.equals(member)) {
                return Boolean.TRUE;
            }
            if (!Boolean.TRUE.equals(redisTemplate.hasKey(key))) {
                return null;
            }
            return Boolean.FALSE;
        } catch (RuntimeException ex) {
            log.warn("读取用户已赞集合缓存失败，降级查库, key={}", key, ex);
            deleteQuietly(key);
            return null;
        }
    }

    /**
     * 批量查询目标是否已赞；集合缓存未命中或异常时返回 empty（由调用方回源）。
     */
    public Optional<Map<Long, Boolean>> findLikedBatch(Long userId, LikeTargetType type,
                                                       Collection<Long> targetIds) {
        if (targetIds == null || targetIds.isEmpty()) {
            return Optional.of(Collections.emptyMap());
        }
        String key = userKey(userId, type);
        try {
            Object[] members = new Object[targetIds.size()];
            int index = 0;
            for (Long targetId : targetIds) {
                members[index++] = String.valueOf(targetId);
            }
            Map<Object, Boolean> flags = redisTemplate.opsForSet().isMember(key, members);
            if (!Boolean.TRUE.equals(redisTemplate.hasKey(key))) {
                return Optional.empty();
            }
            Map<Long, Boolean> result = new LinkedHashMap<>(targetIds.size());
            for (Long targetId : targetIds) {
                Boolean flag = flags == null ? null : flags.get(String.valueOf(targetId));
                result.put(targetId, Boolean.TRUE.equals(flag));
            }
            return Optional.of(result);
        } catch (RuntimeException ex) {
            log.warn("批量读取用户已赞集合缓存失败，降级查库, key={}", key, ex);
            deleteQuietly(key);
            return Optional.empty();
        }
    }

    /**
     * 原子回填用户已赞集合缓存：覆盖旧集合、空集合写入哨兵成员 0，并设置带抖动的过期时间。
     */
    public void putLiked(Long userId, LikeTargetType type, Collection<Long> likedTargetIds) {
        String key = userKey(userId, type);
        try {
            List<Object> args = new ArrayList<>();
            args.add(String.valueOf(userTtl().toMillis()));
            if (likedTargetIds == null || likedTargetIds.isEmpty()) {
                args.add(EMPTY_SENTINEL);
            } else {
                for (Long targetId : likedTargetIds) {
                    args.add(String.valueOf(targetId));
                }
            }
            redisTemplate.execute(PUT_LIKED_SCRIPT, Collections.singletonList(key), args.toArray());
        } catch (RuntimeException ex) {
            log.warn("回填用户已赞集合缓存失败, key={}", key, ex);
            deleteQuietly(key);
        }
    }

    /**
     * 点赞提交后更新用户已赞集合缓存；集合 key 不存在时不创建，由后续读取回源。
     */
    public void addLiked(Long userId, LikeTargetType type, Long targetId) {
        String key = userKey(userId, type);
        try {
            redisTemplate.execute(ADD_LIKED_IF_PRESENT_SCRIPT,
                    Collections.singletonList(key), String.valueOf(targetId));
        } catch (RuntimeException ex) {
            log.warn("更新用户已赞集合缓存失败, key={}", key, ex);
            deleteQuietly(key);
        }
    }

    /**
     * 取消点赞提交后从用户已赞集合缓存移除目标。
     */
    public void removeLiked(Long userId, LikeTargetType type, Long targetId) {
        String key = userKey(userId, type);
        try {
            redisTemplate.opsForSet().remove(key, String.valueOf(targetId));
        } catch (RuntimeException ex) {
            log.warn("移除用户已赞集合缓存失败, key={}", key, ex);
            deleteQuietly(key);
        }
    }

    /**
     * 点赞数缓存 key。
     */
    public static String countKey(LikeTargetType type, Long targetId) {
        return COUNT_KEY_PREFIX + type.name() + ":" + targetId;
    }

    /**
     * 用户已赞集合缓存 key。
     */
    public static String userKey(Long userId, LikeTargetType type) {
        return USER_KEY_PREFIX + userId + ":" + type.name();
    }

    private void deleteQuietly(String key) {
        try {
            redisTemplate.delete(key);
        } catch (RuntimeException ex) {
            log.warn("删除点赞缓存失败, key={}", key, ex);
        }
    }

    private static Duration countTtl() {
        return COUNT_TTL.plusSeconds(ThreadLocalRandom.current().nextLong(COUNT_TTL_JITTER_SECONDS + 1));
    }

    private static Duration userTtl() {
        return USER_TTL.plusSeconds(ThreadLocalRandom.current().nextLong(USER_TTL_JITTER_SECONDS + 1));
    }
}
