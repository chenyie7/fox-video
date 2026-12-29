package com.chenyie7.fox.service.interaction.like.api;

import com.chenyie7.fox.service.interaction.like.constant.LikeTargetType;
import com.chenyie7.fox.service.interaction.like.vo.LikeStatusVO;
import java.util.Collection;
import java.util.Map;

/**
 * 点赞查询能力，供视频等业务模块内嵌查询点赞数与当前用户已赞状态。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
public interface LikeQueryApi {

    /**
     * 查询单个目标的点赞状态。
     *
     * @param userId     当前用户 ID，为 null 时 liked 恒为 false
     * @param targetType 目标类型
     * @param targetId   目标 ID
     * @return 点赞状态
     */
    LikeStatusVO query(Long userId, LikeTargetType targetType, Long targetId);

    /**
     * 批量查询多个目标的点赞状态，返回值按请求的 targetId 去重后保留顺序。
     *
     * @param userId     当前用户 ID，为 null 时所有 liked 恒为 false
     * @param targetType 目标类型
     * @param targetIds  目标 ID 集合
     * @return targetId -> 点赞状态；targetIds 为空时返回空 Map
     */
    Map<Long, LikeStatusVO> batchQuery(Long userId, LikeTargetType targetType, Collection<Long> targetIds);
}
