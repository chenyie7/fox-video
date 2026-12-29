package com.chenyie7.fox.service.interaction.vo;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 收藏夹内容条目，只返回目标引用与收藏时间。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
@Builder
@ToString
public class FavoriteItemVO {

    /**
     * 目标类型枚举名
     */
    private String targetType;

    /**
     * 目标 ID
     */
    private Long targetId;

    /**
     * 收藏时间
     */
    private LocalDateTime favoriteTime;
}
