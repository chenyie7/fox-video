package com.chenyie7.fox.service.file.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 单个分片的上传地址。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Schema(description = "单个分片的上传地址")
@Getter
@ToString
@Setter
public class SignedPartVO {

    /**
     * 分片号
     */
    @Schema(description = "分片号，从 1 开始", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer partNumber;

    /**
     * PUT 预签名地址
     */
    @Schema(description = "对象存储 PUT 预签名直传完整 URL，默认 15 分钟有效，客户端直接 PUT 分片，不可入库",
            example = "https://storage.example.com/bucket/VIDEO_SOURCE/2026/12/"
                    + "a1b2c3d4e5f6470891a2b3c4d5e6f708.mp4?partNumber=1&uploadId=example&X-Amz-Signature=example",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String uploadUrl;
}
