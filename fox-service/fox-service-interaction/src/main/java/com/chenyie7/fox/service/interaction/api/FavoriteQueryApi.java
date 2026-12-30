package com.chenyie7.fox.service.interaction.api;

import com.chenyie7.fox.service.interaction.enums.FavoriteTargetTypeEnum;
import java.util.Collection;
import java.util.Map;

/**
 * 收藏对外查询 API，供视频等业务模块批量补充收藏状态与收藏数。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
public interface FavoriteQueryApi {

    /**
     * 查询单个目标的收藏状态与收藏数。
     *
     * @param userId     当前用户 ID，可为 null，为 null 时 favorited 恒为 false
     * @param targetType 目标类型枚举名，如 VIDEO
     * @param targetId   目标 ID
     * @return 收藏状态与收藏数；未知类型返回 false / 0
     */
    FavoriteQueryResult query(Long userId, FavoriteTargetTypeEnum targetType, Long targetId);

    /**
     * 批量查询目标的收藏状态与收藏数。
     *
     * @param userId     当前用户 ID，可为 null，为 null 时 favorited 恒为 false
     * @param targetType 目标类型枚举名，如 VIDEO
     * @param targetIds  目标 ID 集合
     * @return 以目标 ID 为键的结果；未知类型时每个目标返回 false / 0
     */
    Map<Long, FavoriteQueryResult> batchQuery(Long userId, FavoriteTargetTypeEnum targetType, Collection<Long> targetIds);
}
