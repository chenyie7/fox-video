package com.chenyie7.fox.service.file.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 合并分片时提交的单个分片信息。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Schema(description = "合并分片时提交的单个分片信息")
@Getter
@ToString
@Setter
public class CompletePartRequest {

    /**
     * 分片号，从 1 开始
     */
    @Schema(description = "分片号，从 1 开始，最大不超过初始化返回的 partCount", example = "1",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "分片号不能为空")
    @Min(value = 1, message = "分片号必须大于等于 1")
    private Integer partNumber;

    /**
     * 分片 ETag（来自上传分片时的响应头，可带引号）
     */
    @Schema(description = "分片 ETag（上传分片响应头返回，可带引号或 W/ 前缀，与对象存储记录比较时忽略大小写、引号与 W/ 前缀）",
            example = "\"9b2cf535f27731c974343645a3985328\"", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "分片 ETag 不能为空")
    private String etag;
}
