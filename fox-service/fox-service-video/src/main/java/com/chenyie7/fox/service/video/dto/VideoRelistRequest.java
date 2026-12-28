package com.chenyie7.fox.service.video.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 管理端恢复上架请求。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Getter
@Setter
@ToString
public class VideoRelistRequest {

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
}
