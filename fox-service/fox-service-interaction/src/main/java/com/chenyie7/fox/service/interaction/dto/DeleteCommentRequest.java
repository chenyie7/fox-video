package com.chenyie7.fox.service.interaction.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * 删除评论请求。
 */
@Getter
@Setter
public class DeleteCommentRequest {

    @NotNull(message = "评论ID不能为空")
    private Long commentId;
}
