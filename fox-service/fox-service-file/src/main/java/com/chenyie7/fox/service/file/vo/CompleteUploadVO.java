package com.chenyie7.fox.service.file.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 合并完成结果。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Schema(description = "合并完成结果")
@Getter
@ToString
@Setter
public class CompleteUploadVO {

    /**
     * 上传任务业务编号（非数据库主键）
     */
    @Schema(description = "上传任务业务编号（32 位小写十六进制编号，非数据库主键）",
            example = "a1b2c3d4e5f6470891a2b3c4d5e6f708", requiredMode = Schema.RequiredMode.REQUIRED)
    private String fileNo;

    /**
     * 可入库的资源相对路径，格式为 /{storagePath}
     */
    @Schema(description = "可入库的资源相对路径，以 / 开头，格式为 /{scene}/{yyyy}/{MM}/{fileNo}.{ext}，入库时直接保存该字段",
            example = "/VIDEO_SOURCE/2026/12/a1b2c3d4e5f6470891a2b3c4d5e6f708.mp4",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String resourcePath;

    /**
     * 临时访问地址（GET 预签名，2 小时有效）
     */
    @Schema(description = "临时访问地址（对象存储 GET 预签名完整 URL，默认 2 小时有效，仅供展示，不可入库）",
            example = "https://storage.example.com/bucket/VIDEO_SOURCE/2026/12/"
                    + "a1b2c3d4e5f6470891a2b3c4d5e6f708.mp4?X-Amz-Signature=example",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String accessUrl;
}
