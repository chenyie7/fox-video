package com.chenyie7.fox.service.video.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 管理端恢复上架请求。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Schema(description = "管理端恢复上架请求")
@Getter
@Setter
@ToString
public class VideoRelistRequest {

    /**
     * 稿件 ID
     */
    @NotNull(message = "稿件ID不能为空")
    @Schema(description = "稿件 ID，须为已下架状态", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long videoId;

    /**
     * 稿件版本号
     */
    @NotNull(message = "版本号不能为空")
    @Schema(description = "稿件版本号，用于乐观并发控制，与当前版本不一致时操作失败", example = "2", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer version;
}
