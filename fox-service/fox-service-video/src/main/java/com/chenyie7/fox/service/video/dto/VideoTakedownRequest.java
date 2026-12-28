package com.chenyie7.fox.service.video.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 管理端视频下架请求。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Getter
@Setter
@ToString
public class VideoTakedownRequest {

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
     * 下架原因
     */
    @NotBlank(message = "下架原因不能为空")
    @Size(max = 500, message = "下架原因长度不能超过 500 位")
    private String reason;
}
