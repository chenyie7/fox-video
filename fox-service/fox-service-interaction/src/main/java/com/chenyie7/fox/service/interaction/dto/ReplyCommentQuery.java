package com.chenyie7.fox.service.interaction.dto;

import com.chenyie7.fox.framework.query.PageQuery;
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
public class ReplyCommentQuery extends PageQuery {

    @NotNull(message = "一级评论ID不能为空")
    private Long rootId;
}
