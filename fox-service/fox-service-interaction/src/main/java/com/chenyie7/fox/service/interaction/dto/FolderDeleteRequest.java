package com.chenyie7.fox.service.interaction.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * 删除收藏夹请求。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
@Schema(description = "删除收藏夹请求")
public class FolderDeleteRequest {

    /**
     * 收藏夹 ID
     */
    @Schema(description = "收藏夹 ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "收藏夹ID不能为空")
    private Long folderId;
}
