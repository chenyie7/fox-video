package com.chenyie7.fox.service.admin.dto;

import com.chenyie7.fox.service.admin.constant.AdminConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 更新菜单请求。字段为 null 表示不修改。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString
@Schema(description = "更新菜单请求，字段为 null 表示不修改")
public class MenuUpdateRequest {

    @Schema(description = "菜单ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "菜单ID不能为空")
    private Long id;

    @Schema(description = "父菜单ID，0 表示根节点；不能是自身、子菜单或按钮类型", example = "0",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private Long parentId;

    @Schema(description = "菜单名称，最大 50 位，传入时不能为空白", example = "账号管理",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 50, message = "菜单名称长度不能超过 50 位")
    private String menuName;

    @Schema(description = "菜单类型：DIR 目录，MENU 菜单，BUTTON 按钮权限点", example = "MENU",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Pattern(regexp = "^(DIR|MENU|BUTTON)$", message = "菜单类型不正确")
    private String menuType;

    @Schema(description = "路由路径，最大 200 位，传空串表示清空", example = "/admin/account",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 200, message = "路由路径长度不能超过 200 位")
    private String path;

    @Schema(description = "前端组件路径，最大 200 位，传空串表示清空", example = "admin/account/index",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 200, message = "组件路径长度不能超过 200 位")
    private String component;

    @Schema(description = "图标，最大 100 位，传空串表示清空", example = "user",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 100, message = "图标长度不能超过 100 位")
    private String icon;

    @Schema(description = "权限标识，最大 100 位，传空串表示清空；小写字母/数字开头，可含冒号、下划线、短横线，全局唯一",
            example = "account:list", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 100, message = "权限标识长度不能超过 100 位")
    @Pattern(regexp = AdminConstants.PERM_CODE_REQUEST_REGEX, message = "权限标识格式不正确")
    private String perms;

    @Schema(description = "是否可见：1 可见，0 隐藏", example = "1",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Min(value = 0, message = "可见状态只能为 0 或 1")
    @Max(value = 1, message = "可见状态只能为 0 或 1")
    private Integer visible;

    @Schema(description = "状态：1 启用，0 禁用", example = "1",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Min(value = 0, message = "状态只能为 0 或 1")
    @Max(value = 1, message = "状态只能为 0 或 1")
    private Integer status;

    @Schema(description = "排序值", example = "0", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private Integer sortOrder;
}
