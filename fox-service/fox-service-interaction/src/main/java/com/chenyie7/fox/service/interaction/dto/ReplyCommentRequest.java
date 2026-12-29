package com.chenyie7.fox.service.interaction.dto;

import com.chenyie7.fox.service.interaction.constant.CommentConstants;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "回复评论请求")
public class ReplyCommentRequest {

    @Schema(description = "一级评论 ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "一级评论ID不能为空")
    private Long rootId;

    /**
     * 被回复的二级评论 ID，为空表示直接回复一级评论
     */
    @Schema(description = "被回复的二级评论 ID；可空，为空表示直接回复一级评论", example = "10002",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private Long replyToId;

    @Schema(description = "评论内容，去除首尾空白后 1-1000 字", example = "同意你的观点",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "评论内容不能为空")
    @Size(max = CommentConstants.MAX_CONTENT_LENGTH, message = CommentConstants.CONTENT_TOO_LONG_MESSAGE)
    private String content;
}
