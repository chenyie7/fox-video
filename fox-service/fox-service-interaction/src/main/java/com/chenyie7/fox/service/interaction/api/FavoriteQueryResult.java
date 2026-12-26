package com.chenyie7.fox.service.interaction.api;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

/**
 * 收藏查询结果：当前用户是否收藏及收藏数。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@ToString
@AllArgsConstructor
public class FavoriteQueryResult {

    /**
     * 当前用户是否已收藏；用户未登录时为 false
     */
    private final boolean favorited;

    /**
     * 收藏数（按收藏用户去重）
     */
    private final long favoriteCount;
}
