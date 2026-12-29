package com.chenyie7.fox.service.interaction.dto;

import com.chenyie7.fox.service.interaction.constant.CommentConstants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 回复评论请求。
 */
@Getter
@Setter
public class ReplyCommentRequest {

    @NotNull(message = "一级评论ID不能为空")
    private Long rootId;

    /**
     * 被回复的二级评论 ID，为空表示直接回复一级评论
     */
    private Long replyToId;

    @NotBlank(message = "评论内容不能为空")
    @Size(max = CommentConstants.MAX_CONTENT_LENGTH, message = CommentConstants.CONTENT_TOO_LONG_MESSAGE)
    private String content;
}
