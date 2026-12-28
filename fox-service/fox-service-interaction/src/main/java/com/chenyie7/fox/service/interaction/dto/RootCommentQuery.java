package com.chenyie7.fox.service.interaction.dto;

import com.chenyie7.fox.framework.query.PageQuery;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 一级评论分页查询参数。
 */
@Getter
@Setter
@ToString
public class RootCommentQuery extends PageQuery {

    @NotNull(message = "视频ID不能为空")
    private Long videoId;
}
