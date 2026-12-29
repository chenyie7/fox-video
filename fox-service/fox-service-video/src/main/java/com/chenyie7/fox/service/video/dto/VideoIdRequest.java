package com.chenyie7.fox.service.video.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 视频稿件 ID 请求。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Schema(description = "视频稿件 ID 请求")
@Getter
@Setter
@ToString
public class VideoIdRequest {

    /**
     * 稿件 ID
     */
    @NotNull(message = "稿件ID不能为空")
    @Schema(description = "稿件 ID，须为当前登录用户名下稿件", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long videoId;
}
