package com.chenyie7.fox.service.video.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.chenyie7.fox.common.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 视频审核流水。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName("fox_video_review_log")
public class VideoReviewLog extends BaseEntity {

    /**
     * 视频稿件 ID
     */
    private Long videoId;

    /**
     * 动作：1 提交，2 通过，3 驳回，4 下架，5 恢复上架，6 撤回
     */
    private Integer action;

    /**
     * 操作人类型：1 用户，2 管理员
     */
    private Integer operatorType;

    /**
     * 操作人 ID
     */
    private Long operatorId;

    /**
     * 审核意见或驳回/下架原因
     */
    private String reason;
}
