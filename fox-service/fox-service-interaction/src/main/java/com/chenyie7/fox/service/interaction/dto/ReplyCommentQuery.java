package com.chenyie7.fox.service.interaction.dto;

import com.chenyie7.fox.framework.query.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 楼中楼回复分页查询参数。
 */
@Getter
@Setter
@ToString
@Schema(description = "楼中楼回复分页查询参数")
public class ReplyCommentQuery extends PageQuery {

    @Schema(description = "一级评论 ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "一级评论ID不能为空")
    private Long rootId;
}
