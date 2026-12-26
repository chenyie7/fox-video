package com.chenyie7.fox.service.interaction.model;

import lombok.Getter;
import lombok.Setter;

/**
 * 按视频分组的评论数查询结果。
 */
@Getter
@Setter
public class VideoCommentCount {

    /**
     * 视频 ID
     */
    private Long videoId;

    /**
     * 未删除评论数（一级评论 + 回复）
     */
    private Long commentCount;
}
