package com.chenyie7.fox.service.video.vo;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 用户公开视频列表项。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Getter
@Setter
@ToString
public class VideoCardVO {

    private Long videoId;

    private String title;

    private String coverUrl;

    private Long categoryId;

    private String categoryName;

    private long viewCount;

    private LocalDateTime publishTime;

    private VideoAuthorVO author;
}
