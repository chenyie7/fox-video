package com.chenyie7.fox.service.file.dto;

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
@Getter
@ToString
@Setter
public class CompletePartRequest {

    /**
     * 分片号，从 1 开始
     */
    @NotNull(message = "分片号不能为空")
    @Min(value = 1, message = "分片号必须大于等于 1")
    private Integer partNumber;

    /**
     * 分片 ETag（来自上传分片时的响应头，可带引号）
     */
    @NotBlank(message = "分片 ETag 不能为空")
    private String etag;
}
