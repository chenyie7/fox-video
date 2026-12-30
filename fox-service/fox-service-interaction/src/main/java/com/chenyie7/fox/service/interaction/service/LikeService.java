package com.chenyie7.fox.service.interaction.service;

import com.chenyie7.fox.service.interaction.constant.LikeTargetTypeEnum;
import com.chenyie7.fox.service.interaction.vo.LikeStatusVO;

/**
 * 点赞服务：点赞、取消点赞与状态查询。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
public interface LikeService {

    /**
     * 点赞：重复点赞幂等，不重复计数。
     *
     * @param userId     当前登录用户 ID
     * @param targetType 目标类型枚举名
     * @param targetId   目标 ID
     * @return 点赞后的状态与点赞数
     */
    LikeStatusVO like(Long userId, LikeTargetTypeEnum targetType, Long targetId);

    /**
     * 取消点赞：未点赞时取消幂等成功，计数不出现负数。
     *
     * @param userId     当前登录用户 ID
     * @param targetType 目标类型枚举名
     * @param targetId   目标 ID
     * @return 取消后的状态与点赞数
     */
    LikeStatusVO unlike(Long userId, LikeTargetTypeEnum targetType, Long targetId);

    /**
     * 查询当前用户对目标的点赞状态与点赞数。
     *
     * @param userId     当前登录用户 ID
     * @param targetType 目标类型枚举名
     * @param targetId   目标 ID
     * @return 点赞状态与点赞数
     */
    LikeStatusVO status(Long userId, LikeTargetTypeEnum targetType, Long targetId);
}
