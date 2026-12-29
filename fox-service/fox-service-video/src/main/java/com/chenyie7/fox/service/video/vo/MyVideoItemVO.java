package com.chenyie7.fox.service.video.vo;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 我的稿件列表项。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Getter
@Setter
@ToString
public class MyVideoItemVO {

    private Long videoId;

    private String title;

    private String coverUrl;

    private Integer status;

    private Long categoryId;

    private long viewCount;

    private LocalDateTime publishTime;

    private String rejectReason;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
