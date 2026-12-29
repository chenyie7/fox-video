package com.chenyie7.fox.service.video.dto;

import com.chenyie7.fox.framework.query.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "用户公开稿件分页查询参数，继承分页字段 pageNum、pageSize")
@Getter
@Setter
@ToString(callSuper = true)
public class UserVideoQuery extends PageQuery {

    /**
     * 目标用户 ID
     */
    @NotNull(message = "用户ID不能为空")
    @Schema(description = "目标用户 ID，仅返回该用户已通过的稿件", example = "10002", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long userId;
}
