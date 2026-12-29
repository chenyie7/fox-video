package com.chenyie7.fox.service.file.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 已上传分片信息。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Schema(description = "已上传分片信息")
@Getter
@ToString
@Setter
public class UploadedPartVO {

    /**
     * 分片号
     */
    @Schema(description = "分片号，从 1 开始", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer partNumber;

    /**
     * 分片 ETag
     */
    @Schema(description = "分片 ETag，可空；合并上传时作为 CompletePartRequest.etag 提交",
            example = "\"9b2cf535f27731c974343645a3985328\"", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String etag;

    /**
     * 分片大小（字节，使用基本类型保证 JSON 序列化为数字）
     */
    @Schema(description = "分片大小（字节），对象存储未返回时为 0", example = "10485760",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private long size;
}
