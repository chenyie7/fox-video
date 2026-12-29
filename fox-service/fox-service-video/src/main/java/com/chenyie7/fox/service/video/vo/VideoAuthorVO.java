package com.chenyie7.fox.service.video.vo;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 视频作者信息。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Getter
@Setter
@ToString
public class VideoAuthorVO {

    private Long userId;

    private String nickname;

    private String avatarUrl;
}
