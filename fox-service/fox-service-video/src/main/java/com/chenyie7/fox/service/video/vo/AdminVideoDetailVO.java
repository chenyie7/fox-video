package com.chenyie7.fox.service.video.vo;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 管理端视频详情。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Getter
@Setter
@ToString
public class AdminVideoDetailVO {

    private Long videoId;

    private String title;

    private String intro;

    private Long categoryId;

    private String categoryName;

    private String coverUrl;

    private List<String> tags;

    private AdminVideoAuthorVO author;

    private Integer status;

    private long viewCount;

    private LocalDateTime publishTime;

    private String rejectReason;

    private Long reviewAdminId;

    private LocalDateTime reviewTime;

    private Integer version;

    private List<VideoReviewLogVO> reviewLogs;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
