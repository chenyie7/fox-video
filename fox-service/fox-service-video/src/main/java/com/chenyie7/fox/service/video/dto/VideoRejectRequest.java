package com.chenyie7.fox.service.video.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 管理端审核驳回请求。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Schema(description = "管理端审核驳回请求")
@Getter
@Setter
@ToString
public class VideoRejectRequest {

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
    @Schema(description = "稿件版本号，用于乐观并发控制，与当前版本不一致时审核失败", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer version;

    /**
     * 驳回理由
     */
    @NotBlank(message = "驳回理由不能为空")
    @Size(max = 500, message = "驳回理由长度不能超过 500 位")
    @Schema(description = "驳回理由，不能为空且不能全为空白，最长 500 字",
            example = "画面模糊，请重新上传", requiredMode = Schema.RequiredMode.REQUIRED)
    private String reason;
}
