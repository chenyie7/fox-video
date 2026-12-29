package com.chenyie7.fox.service.interaction.service;

import com.chenyie7.fox.service.interaction.api.FavoriteQueryApi;
import com.chenyie7.fox.service.interaction.api.FavoriteQueryResult;
import com.chenyie7.fox.service.interaction.enums.FavoriteTargetType;
import com.chenyie7.fox.service.interaction.mapper.FavoriteItemMapper;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 收藏对外查询 API 实现，供视频等业务模块调用。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Service
@RequiredArgsConstructor
public class FavoriteQueryService implements FavoriteQueryApi {

    private final FavoriteItemMapper itemMapper;

    private final FavoriteCountService countService;

    @Override
    public FavoriteQueryResult query(Long userId, String targetType, Long targetId) {
        FavoriteTargetType type = FavoriteTargetType.fromName(targetType);
        if (type == null || targetId == null) {
            return new FavoriteQueryResult(false, 0L);
        }
        long favoriteCount = countService.getCount(type, targetId);
        boolean favorited = false;
        if (userId != null) {
            favorited = itemMapper.existsByUserAndTarget(userId, type.getCode(), targetId) != null;
        }
        return new FavoriteQueryResult(favorited, favoriteCount);
    }

    @Override
    public Map<Long, FavoriteQueryResult> batchQuery(Long userId, String targetType, Collection<Long> targetIds) {
        Map<Long, FavoriteQueryResult> result = new LinkedHashMap<>();
        if (targetIds == null || targetIds.isEmpty()) {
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
        FavoriteTargetType type = FavoriteTargetType.fromName(targetType);
        if (type == null) {
            for (Long targetId : uniqueIds) {
                result.put(targetId, new FavoriteQueryResult(false, 0L));
            }
            return result;
        }
        Map<Long, Long> counts = countService.getCounts(type, uniqueIds);
        Set<Long> favoritedIds = Collections.emptySet();
        if (userId != null) {
            List<Long> ids = itemMapper.selectFavoritedTargetIds(userId, type.getCode(), uniqueIds);
            if (ids != null) {
                favoritedIds = new HashSet<>(ids);
            }
        }
        for (Long targetId : uniqueIds) {
            result.put(targetId, new FavoriteQueryResult(favoritedIds.contains(targetId),
                    counts.getOrDefault(targetId, 0L)));
        }
        return result;
    }
}
