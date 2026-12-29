package com.chenyie7.fox.service.file.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 初始化分片上传结果。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Schema(description = "初始化分片上传结果")
@Getter
@ToString
@Setter
public class InitUploadVO {

    /**
     * 上传任务业务编号（非数据库主键）
     */
    @Schema(description = "上传任务业务编号（32 位小写十六进制编号，非数据库主键，后续分片操作均使用该编号）",
            example = "a1b2c3d4e5f6470891a2b3c4d5e6f708", requiredMode = Schema.RequiredMode.REQUIRED)
    private String fileNo;

    /**
     * 分片大小（字节，使用基本类型保证 JSON 序列化为数字）
     */
    @Schema(description = "分片大小（字节），按目标分片数计算并四舍五入到 MB，范围 5MB 至 5GB", example = "10485760",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private long partSize;

    /**
     * 分片数量
     */
    @Schema(description = "分片总数，分片号从 1 到该值", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer partCount;
}
