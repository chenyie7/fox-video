package com.chenyie7.fox.service.file.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 获取分片上传地址请求。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Schema(description = "获取分片上传地址请求")
@Getter
@ToString
@Setter
public class SignPartsRequest {

    /**
     * 上传任务业务编号（由初始化接口返回，非数据库主键）
     */
    @Schema(description = "上传任务业务编号（初始化接口返回的 32 位小写十六进制编号，非数据库主键）",
            example = "a1b2c3d4e5f6470891a2b3c4d5e6f708", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "文件编号不能为空")
    @Size(max = 32, message = "文件编号长度不能超过 32 位")
    private String fileNo;

    /**
     * 分片号列表，单次数量上限由配置 max-parts-per-request 控制
     */
    @Schema(description = "待签名的分片号列表，分片号从 1 开始且不超过初始化返回的 partCount，不能重复；单次最多 1000 个分片",
            example = "[1,2,3]", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "分片号列表不能为空")
    private List<@NotNull(message = "分片号不能为空") Integer> partNumbers;
}
