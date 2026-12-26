package com.chenyie7.fox.service.file.dto;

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
@Getter
@ToString
@Setter
public class InitUploadRequest {

    /**
     * 上传场景，如 VIDEO_SOURCE、VIDEO_COVER、AVATAR
     */
    @NotBlank(message = "上传场景不能为空")
    @Size(max = 32, message = "上传场景长度不能超过 32 位")
    private String scene;

    /**
     * 原始文件名（后端只取文件名部分做校验与记录）
     */
    @NotBlank(message = "文件名不能为空")
    @Size(max = 255, message = "文件名长度不能超过 255 位")
    private String fileName;

    /**
     * 文件大小（字节，必须大于 0，具体校验由 Service 统一返回文件模块错误码）
     */
    @NotNull(message = "文件大小不能为空")
    private Long size;
}
