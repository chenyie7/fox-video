package com.chenyie7.fox.service.video.vo;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 管理端视频作者信息。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Getter
@Setter
@ToString
public class AdminVideoAuthorVO {

    private Long userId;

    private String nickname;
}
