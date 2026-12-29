package com.chenyie7.fox.service.video.vo;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 管理端视频列表项。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Getter
@Setter
@ToString
public class AdminVideoItemVO {

    private Long videoId;

    private String title;

    private String coverUrl;

    private AdminVideoAuthorVO author;

    private Long categoryId;

    private String categoryName;

    private Integer status;

    private long viewCount;

    private LocalDateTime publishTime;

    private String rejectReason;

    private Long reviewAdminId;

    private LocalDateTime reviewTime;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
