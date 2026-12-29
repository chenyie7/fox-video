package com.chenyie7.fox.service.interaction.dto;

import com.chenyie7.fox.service.interaction.enums.FavoriteVisibility;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 修改收藏夹请求，只更新非空字段。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
@Schema(description = "修改收藏夹请求，只更新非空字段")
public class FolderUpdateRequest {

    /**
     * 收藏夹 ID
     */
    @Schema(description = "收藏夹 ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "收藏夹ID不能为空")
    private Long folderId;

    /**
     * 收藏夹名称，1-30 字
     */
    @Schema(description = "收藏夹名称，非空时更新，去除首尾空白后 1-30 字，同一用户下不可重复；可空，不传则不修改",
            example = "我的收藏", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 30, message = "收藏夹名称长度不能超过 30 字")
    @Pattern(regexp = "^.*\\S.*$", message = "收藏夹名称不能为空")
    private String name;

    /**
     * 收藏夹简介，最多 200 字
     */
    @Schema(description = "收藏夹简介，非空时更新，最多 200 字；可空，不传则不修改", example = "更新后的简介",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 200, message = "收藏夹简介长度不能超过 200 字")
    private String description;

    /**
     * 可见性
     */
    @Schema(description = "可见性：PUBLIC（公开）、PRIVATE（私密）；可空，不传则不修改", example = "PUBLIC",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private FavoriteVisibility visibility;
}
