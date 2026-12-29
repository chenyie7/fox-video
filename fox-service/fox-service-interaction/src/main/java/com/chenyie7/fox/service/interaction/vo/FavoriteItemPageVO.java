package com.chenyie7.fox.service.interaction.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 收藏夹内容分页结果。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
@Builder
@ToString
@Schema(description = "收藏夹内容分页结果")
public class FavoriteItemPageVO {

    /**
     * 当前页收藏条目
     */
    @Schema(description = "当前页收藏条目，按收藏时间倒序，无数据时为空数组",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private List<FavoriteItemVO> records;

    /**
     * 总条数
     */
    @Schema(description = "总条数", example = "100", requiredMode = Schema.RequiredMode.REQUIRED)
    private long total;

    /**
     * 页码
     */
    @Schema(description = "当前页码，从 1 开始", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private long pageNum;

    /**
     * 每页条数
     */
    @Schema(description = "每页条数", example = "20", requiredMode = Schema.RequiredMode.REQUIRED)
    private long pageSize;

    /**
     * 收藏夹 ID
     */
    @Schema(description = "收藏夹 ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long folderId;

    /**
     * 收藏夹内明细数
     */
    @Schema(description = "收藏夹内明细数（不含已删除明细）", example = "5",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private long itemCount;
}
