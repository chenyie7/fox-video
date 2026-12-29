package com.chenyie7.fox.service.admin.dto;

import com.chenyie7.fox.framework.query.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "管理员分页查询参数")
public class AdminAccountQuery extends PageQuery {

    /**
     * 用户名/昵称关键字
     */
    @Schema(description = "用户名或昵称前缀关键字，最大 50 位，可空", example = "admin",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 50, message = "关键字长度不能超过 50 位")
    private String keyword;

    /**
     * 状态：1 正常，0 禁用
     */
    @Schema(description = "状态：1 正常，0 禁用，可空", example = "1",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Min(value = 0, message = "状态只能为 0 或 1")
    @Max(value = 1, message = "状态只能为 0 或 1")
    private Integer status;
}
