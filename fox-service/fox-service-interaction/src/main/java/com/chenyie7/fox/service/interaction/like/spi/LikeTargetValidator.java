package com.chenyie7.fox.service.interaction.like.spi;

import com.chenyie7.fox.service.interaction.like.constant.LikeTargetType;

/**
 * 点赞目标校验 SPI：各业务模块按目标类型注册实现，校验目标是否存在且可点赞。
 * <p>
 * 实现类注册为 Spring Bean 后由 interaction 自动发现；同一目标类型只允许一个实现。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
public interface LikeTargetValidator {

    /**
     * 该实现支持的点赞目标类型。
     */
    LikeTargetType targetType();

    /**
     * 判断目标当前是否可点赞，目标不存在或不可点赞时返回 false。
     */
    boolean isLikeable(Long targetId);
}
