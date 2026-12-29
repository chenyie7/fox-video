package com.chenyie7.fox.service.interaction.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * 收藏夹排序请求，传入用户全部收藏夹 ID 的完整顺序。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
@Schema(description = "收藏夹排序请求，传入用户全部收藏夹 ID 的完整顺序")
public class FolderSortRequest {

    /**
     * 收藏夹 ID 顺序列表
     */
    @Schema(description = "收藏夹 ID 顺序列表，必须恰好包含当前用户全部收藏夹（含默认收藏夹）且不重复，最多 20 个；"
            + "可空，但为空或与现有收藏夹集合不一致时返回 A14008",
            example = "[10001, 10002]", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 20, message = "收藏夹ID数量不能超过 20 个")
    private List<Long> folderIds;
}
