package com.chenyie7.fox.service.interaction.dto;

import com.chenyie7.fox.service.interaction.enums.FavoriteTargetTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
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
     * 目标类型：VIDEO（视频）
     */
    @Schema(description = "收藏目标类型：目前仅支持 VIDEO（视频），区分大小写", example = "VIDEO",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull
    private FavoriteTargetTypeEnum targetType;

    /**
     * 目标 ID
     */
    @Schema(description = "收藏目标 ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull
    private Long targetId;

    /**
     * 收藏夹 ID 列表，缺省或为空时从全部收藏夹移除
     */
    @Schema(description = "收藏夹 ID 列表，最多 20 个，须均为当前用户自建收藏夹；可空，缺省或为空时从全部收藏夹移除",
            example = "[10001, 10002]", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 20)
    private List<Long> folderIds;
}
