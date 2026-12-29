package com.chenyie7.fox.service.interaction.vo;

import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "收藏夹内容条目，只返回目标引用与收藏时间")
public class FavoriteItemVO {

    /**
     * 目标类型枚举名
     */
    @Schema(description = "目标类型枚举名：VIDEO（视频）", example = "VIDEO",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String targetType;

    /**
     * 目标 ID
     */
    @Schema(description = "目标 ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long targetId;

    /**
     * 收藏时间
     */
    @Schema(description = "收藏时间", example = "2026-12-25T10:00:00",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime favoriteTime;
}
