package com.chenyie7.fox.service.video.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 管理端审核驳回请求。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Getter
@Setter
@ToString
public class VideoRejectRequest {

    /**
     * 稿件 ID
     */
    @NotNull(message = "稿件ID不能为空")
    private Long videoId;

    /**
     * 稿件版本号
     */
    @NotNull(message = "版本号不能为空")
    private Integer version;

    /**
     * 驳回理由
     */
    @NotBlank(message = "驳回理由不能为空")
    @Size(max = 500, message = "驳回理由长度不能超过 500 位")
    private String reason;
}
