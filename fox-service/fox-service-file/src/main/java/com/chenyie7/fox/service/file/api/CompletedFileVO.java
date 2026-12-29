package com.chenyie7.fox.service.file.api;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 已完成上传的文件信息，供其他模块校验并引用文件。
 *
 * @author chenyie7
 * @date 2026/12/28
 */
@Schema(description = "已完成上传的文件信息（文件模块跨模块接口返回值）")
@Getter
@Setter
@ToString
public class CompletedFileVO {

    /**
     * 上传任务业务编号
     */
    @Schema(description = "上传任务业务编号（32 位小写十六进制编号，非数据库主键）",
            example = "a1b2c3d4e5f6470891a2b3c4d5e6f708", requiredMode = Schema.RequiredMode.REQUIRED)
    private String fileNo;

    /**
     * 对象存储 key，不带前导 /
     */
    @Schema(description = "对象存储 key，不带前导 /，格式为 {scene}/{yyyy}/{MM}/{fileNo}.{ext}",
            example = "VIDEO_SOURCE/2026/12/a1b2c3d4e5f6470891a2b3c4d5e6f708.mp4",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String storagePath;

    /**
     * 文件 MIME 类型
     */
    @Schema(description = "文件 MIME 类型（小写、不带参数，如 video/mp4、image/jpeg）", example = "video/mp4",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String contentType;

    /**
     * 文件大小（字节）
     */
    @Schema(description = "文件大小（字节），任务未记录时为 0", example = "10485760",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private long fileSize;
}
