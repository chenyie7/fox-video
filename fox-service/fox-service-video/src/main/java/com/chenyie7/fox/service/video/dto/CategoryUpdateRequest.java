package com.chenyie7.fox.service.video.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 更新分类请求。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Schema(description = "更新分类请求")
@Getter
@Setter
@ToString
public class CategoryUpdateRequest {

    /**
     * 分类 ID
     */
    @NotNull(message = "分类ID不能为空")
    @Schema(description = "分类 ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long id;

    /**
     * 分类名称
     */
    @NotBlank(message = "分类名称不能为空")
    @Size(max = 50, message = "分类名称长度不能超过 50 位")
    @Schema(description = "分类名称，忽略首尾空白后不能为空，未删除分类内唯一（排除自身），长度不超过 50 字",
            example = "音乐", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    /**
     * 排序值，未传默认 0
     */
    @Schema(description = "排序值，升序展示，未传默认重置为 0", example = "0", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private Integer sortOrder;
}
