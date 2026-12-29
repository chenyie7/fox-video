package com.chenyie7.fox.service.file.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 获取分片上传地址结果。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Schema(description = "获取分片上传地址结果")
@Getter
@ToString
@Setter
public class SignPartsVO {

    /**
     * 分片上传地址列表
     */
    @Schema(description = "分片上传地址列表，顺序与请求的分片号列表一致", example = "[{partNumber:1}]",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private List<SignedPartVO> parts;

    /**
     * 地址有效期（秒，使用基本类型保证 JSON 序列化为数字）
     */
    @Schema(description = "上传地址有效期（秒），默认 900（15 分钟）", example = "900",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private long expiresInSeconds;
}
