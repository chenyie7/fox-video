package com.chenyie7.fox.service.interaction.vo;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 一级评论返回结果。
 */
@Getter
@Setter
@ToString
public class RootCommentVO {

    /**
     * 评论 ID（字符串）
     */
    private String commentId;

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
     * 评论内容
     */
    private String content;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 该楼未删除回复数（不含已删除占位）
     */
    private Integer replyCount;

    /**
     * 前 2 条可见回复预览（按时间正序）
     */
    private List<ReplyCommentVO> previewReplies;
}
