package com.chenyie7.fox.service.interaction.vo;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 二级回复返回结果。
 */
@Getter
@Setter
@ToString
public class ReplyCommentVO {

    /**
     * 评论 ID（字符串）
     */
    private String commentId;

    /**
     * 所属一级评论 ID（字符串）
     */
    private String rootId;

    /**
     * 被回复的二级评论 ID（字符串），直接回复一级评论时为 null
     */
    private String replyToId;

    /**
     * 作者对外 userId（uid 字符串）
     */
    private String userId;

    /**
     * 作者昵称
     */
    private String nickname;

    /**
     * 作者头像访问地址
     */
    private String avatarUrl;

    /**
     * 评论内容，已删除占位为 null
     */
    private String content;

    /**
     * 是否为已删除占位
     */
    private Boolean deleted;

    /**
     * 被回复人对外 userId（uid 字符串）
     */
    private String replyToUserId;

    /**
     * 被回复人昵称
     */
    private String replyToNickname;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
