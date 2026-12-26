package com.chenyie7.fox.service.interaction.dto;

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
public class PublishCommentRequest {

    @NotNull(message = "视频ID不能为空")
    private Long videoId;

    @NotBlank(message = "评论内容不能为空")
    @Size(max = 1000, message = "评论内容不能超过 1000 字")
    private String content;
}
