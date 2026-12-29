package com.chenyie7.fox.service.video.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 分类 ID 请求。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Schema(description = "分类 ID 请求")
@Getter
@Setter
@ToString
public class CategoryIdRequest {

    /**
     * 分类 ID
     */
    @NotNull(message = "分类ID不能为空")
    @Schema(description = "分类 ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long id;
}
