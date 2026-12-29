package com.chenyie7.fox.service.video.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 视频播放地址结果。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Schema(description = "视频播放地址结果")
@Getter
@Setter
@ToString
public class PlayUrlVO {

    @Schema(description = "对象存储预签名播放地址（完整 URL，携带签名与有效期），非 base-url 拼接的相对路径",
            example = "https://storage.example.com/fox-video/VIDEO_SOURCE/2026/12/"
                    + "a1b2c3d4e5f6470891a2b3c4d5e6f708.mp4?X-Amz-Signature=example",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String playUrl;

    @Schema(description = "播放地址有效期（秒），默认 7200（2 小时），可通过 fox.video.play-url-expire 配置",
            example = "7200", requiredMode = Schema.RequiredMode.REQUIRED)
    private long expiresInSeconds;
}
