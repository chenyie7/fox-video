package com.chenyie7.fox.service.interaction.dto;

import com.chenyie7.fox.service.interaction.constant.CommentConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 发表一级评论请求。
 */
@Getter
@Setter
@Schema(description = "发表一级评论请求")
public class PublishCommentRequest {

    @Schema(description = "视频 ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "视频ID不能为空")
    private Long videoId;

    @Schema(description = "评论内容，去除首尾空白后 1-1000 字", example = "这个视频真不错",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "评论内容不能为空")
    @Size(max = CommentConstants.MAX_CONTENT_LENGTH, message = CommentConstants.CONTENT_TOO_LONG_MESSAGE)
    private String content;
}
