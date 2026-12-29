package com.chenyie7.fox.service.file.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 合并分片请求。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Schema(description = "合并分片请求")
@Getter
@ToString
@Setter
public class CompleteUploadRequest {

    /**
     * 上传任务业务编号（由初始化接口返回，非数据库主键）
     */
    @Schema(description = "上传任务业务编号（初始化接口返回的 32 位小写十六进制编号，非数据库主键）",
            example = "a1b2c3d4e5f6470891a2b3c4d5e6f708", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "文件编号不能为空")
    @Size(max = 32, message = "文件编号长度不能超过 32 位")
    private String fileNo;

    /**
     * 已上传分片信息列表，单次数量上限由配置 max-parts-per-request 控制
     */
    @Schema(description = "已上传分片信息列表，必须覆盖 1 到 partCount 的全部分片且分片号不能重复；单次最多 1000 个分片",
            example = "[1,2,3]", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "分片列表不能为空")
    @Valid
    private List<CompletePartRequest> parts;
}
