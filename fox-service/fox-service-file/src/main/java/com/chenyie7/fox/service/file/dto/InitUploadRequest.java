package com.chenyie7.fox.service.file.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 初始化分片上传请求。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Schema(description = "初始化分片上传请求")
@Getter
@ToString
@Setter
public class InitUploadRequest {

    /**
     * 上传场景，如 VIDEO_SOURCE、VIDEO_COVER、AVATAR
     */
    @Schema(description = "上传场景，支持 VIDEO_SOURCE（视频源文件）、VIDEO_COVER（视频封面）、AVATAR（用户头像），不区分大小写，首尾空白会被忽略",
            example = "VIDEO_SOURCE", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "上传场景不能为空")
    @Size(max = 32, message = "上传场景长度不能超过 32 位")
    private String scene;

    /**
     * 原始文件名（后端只取文件名部分做校验与记录）
     */
    @Schema(description = "原始文件名（含扩展名），后端只取文件名部分并按扩展名校验是否属于场景白名单",
            example = "demo.mp4", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "文件名不能为空")
    @Size(max = 255, message = "文件名长度不能超过 255 位")
    private String fileName;

    /**
     * 文件大小（字节，必须大于 0，具体校验由 Service 统一返回文件模块错误码）
     */
    @Schema(description = "文件大小（字节），必须大于 0 且不超过场景大小上限（默认配置：VIDEO_SOURCE 50GB，VIDEO_COVER、AVATAR 5MB）",
            example = "10485760", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "文件大小不能为空")
    private Long size;
}
