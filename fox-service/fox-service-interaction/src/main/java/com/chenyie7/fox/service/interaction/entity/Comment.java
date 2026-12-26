package com.chenyie7.fox.service.interaction.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.chenyie7.fox.common.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;

/**
 * 视频评论（一级评论与楼中楼回复共用）。
 */
@Getter
@Setter
@TableName("fox_comment")
public class Comment extends BaseEntity {

    /**
     * 视频 ID
     */
    private Long videoId;

    /**
     * 评论作者用户 ID
     */
    private Long userId;

    /**
     * 一级评论 ID；一级评论为 null，回复为所属一级评论 ID
     */
    private Long rootId;

    /**
     * 被回复的二级评论 ID；直接回复一级评论时为 null
     */
    private Long replyToId;

    /**
     * 被回复回复的作者用户 ID，与 replyToId 同时有值
     */
    private Long replyToUserId;

    /**
     * 纯文本评论内容，逻辑删除时置为空串
     */
    private String content;

    /**
     * 一级评论所属未删除回复数（不含已删除占位）
     */
    private Integer replyCount;
}
