package com.chenyie7.fox.service.video.dto;

import com.chenyie7.fox.framework.query.PageQuery;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 管理端视频列表分页查询参数。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Getter
@Setter
@ToString(callSuper = true)
public class AdminVideoQuery extends PageQuery {

    /**
     * 状态筛选：0 草稿，1 待审核，2 已通过，3 已驳回，4 已下架
     */
    @Min(value = 0, message = "状态只能为 0 到 4")
    @Max(value = 4, message = "状态只能为 0 到 4")
    private Integer status;

    /**
     * 分类 ID 筛选
     */
    private Long categoryId;

    /**
     * 作者用户 ID 筛选
     */
    private Long userId;
}
