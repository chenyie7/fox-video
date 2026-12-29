package com.chenyie7.fox.service.video.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 管理端审核通过请求。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Schema(description = "管理端审核通过请求")
@Getter
@Setter
@ToString
public class VideoApproveRequest {

    /**
     * 稿件 ID
     */
    @NotNull(message = "稿件ID不能为空")
    @Schema(description = "稿件 ID，须为待审核状态", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long videoId;

    /**
     * 稿件版本号
     */
    @NotNull(message = "版本号不能为空")
    @Schema(description = "稿件版本号，用于乐观并发控制，与当前版本不一致时审核失败", example = "0", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer version;
}
