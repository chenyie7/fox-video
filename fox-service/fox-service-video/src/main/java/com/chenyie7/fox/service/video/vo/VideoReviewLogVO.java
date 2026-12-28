package com.chenyie7.fox.service.video.vo;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 视频审核流水展示项。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Getter
@Setter
@ToString
public class VideoReviewLogVO {

    private Long id;

    private Integer action;

    private Integer operatorType;

    private Long operatorId;

    private String reason;

    private LocalDateTime createTime;
}
