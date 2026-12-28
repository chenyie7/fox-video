package com.chenyie7.fox.service.video.dto;

import com.chenyie7.fox.framework.query.PageQuery;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 用户公开稿件分页查询参数。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Getter
@Setter
@ToString(callSuper = true)
public class UserVideoQuery extends PageQuery {

    /**
     * 目标用户 ID
     */
    @NotNull(message = "用户ID不能为空")
    private Long userId;
}
