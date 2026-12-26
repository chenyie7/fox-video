package com.chenyie7.fox.service.admin.dto;

import com.chenyie7.fox.framework.query.PageQuery;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 管理员列表分页查询参数。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString
public class AdminAccountQuery extends PageQuery {

    /**
     * 用户名/昵称关键字
     */
    @Size(max = 50, message = "关键字长度不能超过 50 位")
    private String keyword;

    /**
     * 状态：1 正常，0 禁用
     */
    @Min(value = 0, message = "状态只能为 0 或 1")
    @Max(value = 1, message = "状态只能为 0 或 1")
    private Integer status;
}
