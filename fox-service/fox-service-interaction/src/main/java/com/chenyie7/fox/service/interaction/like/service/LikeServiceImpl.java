package com.chenyie7.fox.service.interaction.like.service;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCode;
import com.chenyie7.fox.service.interaction.like.api.LikeQueryApi;
import com.chenyie7.fox.service.interaction.like.cache.LikeCache;
import com.chenyie7.fox.service.interaction.like.constant.LikeTargetType;
import com.chenyie7.fox.service.interaction.like.entity.Like;
import com.chenyie7.fox.service.interaction.like.entity.LikeCount;
import com.chenyie7.fox.service.interaction.like.exception.LikeErrorCode;
import com.chenyie7.fox.service.interaction.like.mapper.LikeCountMapper;
import com.chenyie7.fox.service.interaction.like.mapper.LikeMapper;
import com.chenyie7.fox.service.interaction.like.spi.LikeTargetValidator;
import com.chenyie7.fox.service.interaction.like.spi.LikeTargetValidatorRegistry;
import com.chenyie7.fox.service.interaction.like.support.AfterCommitExecutor;
import com.chenyie7.fox.service.interaction.like.vo.LikeStatusVO;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import me.ahoo.cosid.snowflake.SnowflakeId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 点赞服务实现：数据库为最终数据来源，Redis 缓存只做加速。
 * <p>
 * 点赞依赖业务模块的 {@link LikeTargetValidator} 校验目标可赞；
 * 取消点赞不校验目标是否存在，下架后仍允许取消。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Service
@RequiredArgsConstructor
public class LikeServiceImpl implements LikeService, LikeQueryApi {

    private static final long LIKE_COUNT_DELTA = 1L;

    private final LikeMapper likeMapper;

    private final LikeCountMapper likeCountMapper;

    private final LikeCache likeCache;

    private final LikeTargetValidatorRegistry validatorRegistry;

    private final SnowflakeId snowflakeId;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LikeStatusVO like(Long userId, String targetType, Long targetId) {
        Long uid = requireUserId(userId);
        LikeTargetType type = resolveTargetType(targetType);
        Long id = requireTargetId(targetId);
        LikeTargetValidator validator = validatorRegistry.require(type);
        if (!validator.isLikeable(id)) {
            throw new BizException(LikeErrorCode.TARGET_NOT_LIKEABLE);
        }
        LocalDateTime now = LocalDateTime.now();
        Like like = new Like();
        like.setId(snowflakeId.generate());
        like.setUserId(uid);
        like.setTargetType(type.getCode());
        like.setTargetId(id);
        like.setCreateTime(now);
        like.setUpdateTime(now);
        boolean inserted = likeMapper.insertIgnoreDuplicate(like) > 0;
        if (inserted) {
            LikeCount count = new LikeCount();
            count.setId(snowflakeId.generate());
            count.setTargetType(type.getCode());
            count.setTargetId(id);
            count.setCreateTime(now);
            count.setUpdateTime(now);
            likeCountMapper.increment(count);
        }
        long likeCount = loadCountFromDatabase(type, id);
        AfterCommitExecutor.execute(() -> {
            if (inserted) {
                likeCache.incrementCountIfPresent(type, id, LIKE_COUNT_DELTA);
            }
            likeCache.addLiked(uid, type, id);
        });
        return LikeStatusVO.of(true, likeCount);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LikeStatusVO unlike(Long userId, String targetType, Long targetId) {
        Long uid = requireUserId(userId);
        LikeTargetType type = resolveTargetType(targetType);
        Long id = requireTargetId(targetId);
        LocalDateTime now = LocalDateTime.now();
        boolean removed = likeMapper.logicalDelete(uid, type.getCode(), id, now) > 0;
        if (removed) {
            likeCountMapper.decrement(type.getCode(), id, now);
        }
        long likeCount = loadCountFromDatabase(type, id);
        AfterCommitExecutor.execute(() -> {
            likeCache.removeLiked(uid, type, id);
            if (removed) {
                likeCache.incrementCountIfPresent(type, id, -LIKE_COUNT_DELTA);
            }
        });
        return LikeStatusVO.of(false, likeCount);
    }

    @Override
    public LikeStatusVO status(Long userId, String targetType, Long targetId) {
        LikeTargetType type = resolveTargetType(targetType);
        Long id = requireTargetId(targetId);
        return queryInternal(userId, type, id);
    }

    @Override
    public LikeStatusVO query(Long userId, LikeTargetType targetType, Long targetId) {
        LikeTargetType type = requireTargetTypeEnum(targetType);
        Long id = requireTargetId(targetId);
        return queryInternal(userId, type, id);
    }

    @Override
    public Map<Long, LikeStatusVO> batchQuery(Long userId, LikeTargetType targetType, Collection<Long> targetIds) {
        LikeTargetType type = requireTargetTypeEnum(targetType);
        if (targetIds == null || targetIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Set<Long> distinctIds = new LinkedHashSet<>();
        for (Long targetId : targetIds) {
            distinctIds.add(requireTargetId(targetId));
        }
        List<Long> ids = new ArrayList<>(distinctIds);
        Map<Long, Boolean> likedMap = resolveLikedBatch(userId, type, ids);
        Map<Long, Long> countMap = resolveCountBatch(type, ids);
        Map<Long, LikeStatusVO> result = new LinkedHashMap<>(ids.size());
        for (Long id : ids) {
            boolean liked = Boolean.TRUE.equals(likedMap.get(id));
            long likeCount = countMap.getOrDefault(id, 0L);
            result.put(id, LikeStatusVO.of(liked, likeCount));
        }
        return result;
    }

    private LikeStatusVO queryInternal(Long userId, LikeTargetType type, Long targetId) {
        boolean liked = resolveLiked(userId, type, targetId);
        long likeCount = resolveCount(type, targetId);
        return LikeStatusVO.of(liked, likeCount);
    }

    private boolean resolveLiked(Long userId, LikeTargetType type, Long targetId) {
        if (userId == null) {
            return false;
        }
        Boolean cached = likeCache.findLiked(userId, type, targetId);
        if (cached != null) {
            return cached;
        }
        Set<Long> likedIds = loadLikedIdsFromDatabase(userId, type);
        likeCache.putLiked(userId, type, likedIds);
        return likedIds.contains(targetId);
    }

    private Map<Long, Boolean> resolveLikedBatch(Long userId, LikeTargetType type, List<Long> targetIds) {
        if (userId == null) {
            return Collections.emptyMap();
        }
        Optional<Map<Long, Boolean>> cached = likeCache.findLikedBatch(userId, type, targetIds);
        if (cached.isPresent()) {
            return cached.get();
        }
        Set<Long> likedIds = loadLikedIdsFromDatabase(userId, type);
        likeCache.putLiked(userId, type, likedIds);
        Map<Long, Boolean> result = new HashMap<>(targetIds.size());
        for (Long targetId : targetIds) {
            result.put(targetId, likedIds.contains(targetId));
        }
        return result;
    }

    private Set<Long> loadLikedIdsFromDatabase(Long userId, LikeTargetType type) {
        List<Long> targetIds = likeMapper.selectTargetIdsByUser(userId, type.getCode());
        if (targetIds == null || targetIds.isEmpty()) {
            return Collections.emptySet();
        }
        return new HashSet<>(targetIds);
    }

    private long resolveCount(LikeTargetType type, Long targetId) {
        Long cached = likeCache.getCount(type, targetId);
        if (cached != null) {
            return cached;
        }
        long likeCount = loadCountFromDatabase(type, targetId);
        likeCache.putCount(type, targetId, likeCount);
        return likeCount;
    }

    private Map<Long, Long> resolveCountBatch(LikeTargetType type, List<Long> targetIds) {
        Map<Long, Long> counts = new LinkedHashMap<>(targetIds.size());
        List<Long> missingIds = new ArrayList<>();
        for (Long targetId : targetIds) {
            Long cached = likeCache.getCount(type, targetId);
            if (cached != null) {
                counts.put(targetId, cached);
            } else {
                missingIds.add(targetId);
            }
        }
        if (missingIds.isEmpty()) {
            return counts;
        }
        Map<Long, Long> databaseCounts = new HashMap<>(missingIds.size());
        List<LikeCount> rows = likeCountMapper.selectByTargets(type.getCode(), missingIds);
        if (rows != null) {
            for (LikeCount row : rows) {
                if (row != null && row.getTargetId() != null) {
                    long value = row.getLikeCount() == null ? 0L : row.getLikeCount();
                    databaseCounts.put(row.getTargetId(), Math.max(0L, value));
                }
            }
        }
        for (Long targetId : missingIds) {
            long likeCount = databaseCounts.getOrDefault(targetId, 0L);
            counts.put(targetId, likeCount);
            likeCache.putCount(type, targetId, likeCount);
        }
        return counts;
    }

    private long loadCountFromDatabase(LikeTargetType type, Long targetId) {
        Long count = likeCountMapper.selectLikeCount(type.getCode(), targetId);
        if (count == null) {
            return 0L;
        }
        return Math.max(0L, count);
    }

    private LikeTargetType resolveTargetType(String targetType) {
        LikeTargetType type = LikeTargetType.fromName(targetType);
        if (type == null) {
            throw new BizException(LikeErrorCode.TARGET_TYPE_NOT_SUPPORTED);
        }
        return type;
    }

    private LikeTargetType requireTargetTypeEnum(LikeTargetType targetType) {
        if (targetType == null) {
            throw new BizException(LikeErrorCode.TARGET_TYPE_NOT_SUPPORTED);
        }
        return targetType;
    }

    private Long requireUserId(Long userId) {
        if (userId == null) {
            throw new BizException(CommonErrorCode.UNAUTHORIZED);
        }
        return userId;
    }

    private Long requireTargetId(Long targetId) {
        if (targetId == null || targetId <= 0) {
            throw new BizException(LikeErrorCode.TARGET_ID_INVALID);
        }
        return targetId;
    }
}
