package com.chenyie7.fox.service.video.vo;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 视频播放地址结果。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Getter
@Setter
@ToString
public class PlayUrlVO {

    private String playUrl;

    private long expiresInSeconds;
}
