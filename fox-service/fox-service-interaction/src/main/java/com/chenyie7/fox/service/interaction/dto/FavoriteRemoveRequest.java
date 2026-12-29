package com.chenyie7.fox.service.interaction.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * 取消收藏请求。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
@Schema(description = "取消收藏请求")
public class FavoriteRemoveRequest {

    /**
     * 目标类型枚举名，如 VIDEO
     */
    @Schema(description = "收藏目标类型枚举名，目前仅支持 VIDEO（视频）", example = "VIDEO",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "收藏目标类型不能为空")
    private String targetType;

    /**
     * 目标 ID
     */
    @Schema(description = "收藏目标 ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "收藏目标ID不能为空")
    private Long targetId;

    /**
     * 收藏夹 ID 列表，缺省或为空时从全部收藏夹移除
     */
    @Schema(description = "收藏夹 ID 列表，最多 20 个，须均为当前用户自建收藏夹；可空，缺省或为空时从全部收藏夹移除",
            example = "[10001, 10002]", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 20, message = "收藏夹ID数量不能超过 20 个")
    private List<Long> folderIds;
}
