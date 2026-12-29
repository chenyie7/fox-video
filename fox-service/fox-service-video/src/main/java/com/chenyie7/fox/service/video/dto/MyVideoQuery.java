package com.chenyie7.fox.service.video.dto;

import com.chenyie7.fox.framework.query.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 我的稿件分页查询参数。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Schema(description = "我的稿件分页查询参数，继承分页字段 pageNum、pageSize")
@Getter
@Setter
@ToString(callSuper = true)
public class MyVideoQuery extends PageQuery {

    /**
     * 状态筛选：0 草稿，1 待审核，2 已通过，3 已驳回，4 已下架
     */
    @Min(value = 0, message = "状态只能为 0 到 4")
    @Max(value = 4, message = "状态只能为 0 到 4")
    @Schema(description = "状态筛选：0 草稿，1 待审核，2 已通过，3 已驳回，4 已下架，不传查全部",
            example = "1", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private Integer status;
}
