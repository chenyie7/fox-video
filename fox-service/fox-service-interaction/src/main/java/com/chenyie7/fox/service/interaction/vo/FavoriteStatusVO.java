package com.chenyie7.fox.service.interaction.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 收藏状态结果：收藏、取消收藏与状态查询共用。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
@Builder
@ToString
@Schema(description = "收藏状态结果：收藏、取消收藏与状态查询共用")
public class FavoriteStatusVO {

    /**
     * 当前用户是否收藏了该目标（至少在一个收藏夹中）
     */
    @Schema(description = "当前用户是否收藏了该目标（至少在一个收藏夹中）", example = "true",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private boolean favorited;

    /**
     * 收藏数（按收藏用户去重）
     */
    @Schema(description = "收藏数（按收藏用户去重）", example = "12", requiredMode = Schema.RequiredMode.REQUIRED)
    private long favoriteCount;

    /**
     * 当前用户包含该目标的收藏夹 ID 列表
     */
    @Schema(description = "当前用户包含该目标的收藏夹 ID 列表，未收藏时为空数组", example = "[\"10001\",\"10002\"]",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Long> folderIds;
}
