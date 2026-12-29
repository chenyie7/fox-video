package com.chenyie7.fox.service.interaction.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * 删除评论请求。
 */
@Getter
@Setter
@Schema(description = "删除评论请求")
public class DeleteCommentRequest {

    @Schema(description = "评论 ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "评论ID不能为空")
    private Long commentId;
}
