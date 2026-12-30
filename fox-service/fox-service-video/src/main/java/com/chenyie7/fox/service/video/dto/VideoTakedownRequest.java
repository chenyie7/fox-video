package com.chenyie7.fox.service.video.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 管理端视频下架请求。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Schema(description = "管理端视频下架请求")
@Getter
@Setter
@ToString
public class VideoTakedownRequest {

    /**
     * 稿件 ID
     */
    @NotNull
    @Schema(description = "稿件 ID，须为已通过状态", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long videoId;

    /**
     * 稿件版本号
     */
    @NotNull
    @Schema(description = "稿件版本号，用于乐观并发控制，与当前版本不一致时操作失败", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer version;

    /**
     * 下架原因
     */
    @NotBlank
    @Size(max = 500)
    @Schema(description = "下架原因，不能为空且不能全为空白，最长 500 字", example = "内容涉嫌违规", requiredMode = Schema.RequiredMode.REQUIRED)
    private String reason;
}
