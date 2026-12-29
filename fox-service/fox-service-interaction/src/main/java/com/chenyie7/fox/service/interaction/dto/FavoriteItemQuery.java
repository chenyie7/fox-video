package com.chenyie7.fox.service.interaction.dto;

import com.chenyie7.fox.framework.query.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 收藏夹内容分页查询参数。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
@ToString(callSuper = true)
@Schema(description = "收藏夹内容分页查询参数")
public class FavoriteItemQuery extends PageQuery {

    /**
     * 收藏夹 ID
     */
    @Schema(description = "收藏夹 ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "收藏夹ID不能为空")
    private Long folderId;
}
