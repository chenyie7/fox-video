package com.chenyie7.fox.service.interaction.api;

import com.chenyie7.fox.service.interaction.enums.FavoriteTargetTypeEnum;

/**
 * 收藏目标校验扩展点。业务模块按目标类型注册实现，校验目标存在且可收藏。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
public interface FavoriteTargetValidator {

    /**
     * 支持的收藏目标类型。
     */
    FavoriteTargetTypeEnum targetType();

    /**
     * 目标是否可收藏。目标不存在或不可收藏时返回 false。
     */
    boolean isFavoritable(Long targetId);
}
