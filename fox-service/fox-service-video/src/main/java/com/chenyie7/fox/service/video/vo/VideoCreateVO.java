package com.chenyie7.fox.service.video.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 创建视频草稿结果。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Schema(description = "创建视频草稿结果")
@Getter
@Setter
@ToString
public class VideoCreateVO {

    /**
     * 稿件 ID
     */
    @Schema(description = "新创建的稿件 ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long videoId;
}
