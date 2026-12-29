package com.chenyie7.fox.service.admin.dto;

import com.chenyie7.fox.service.admin.constant.AdminConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 创建菜单请求。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString
@Schema(description = "创建菜单请求")
public class MenuCreateRequest {

    @Schema(description = "父菜单ID，不传或 0 表示根节点，父菜单不能为按钮类型", example = "0",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private Long parentId;

    @Schema(description = "菜单名称，最大 50 位", example = "账号管理",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "菜单名称不能为空")
    @Size(max = 50, message = "菜单名称长度不能超过 50 位")
    private String menuName;

    @Schema(description = "菜单类型：DIR 目录，MENU 菜单，BUTTON 按钮权限点", example = "MENU",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "菜单类型不能为空")
    @Pattern(regexp = "^(DIR|MENU|BUTTON)$", message = "菜单类型不正确")
    private String menuType;

    @Schema(description = "路由路径，最大 200 位，可空", example = "/admin/account",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 200, message = "路由路径长度不能超过 200 位")
    private String path;

    @Schema(description = "前端组件路径，最大 200 位，可空", example = "admin/account/index",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 200, message = "组件路径长度不能超过 200 位")
    private String component;

    @Schema(description = "图标，最大 100 位，可空", example = "user",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 100, message = "图标长度不能超过 100 位")
    private String icon;

    @Schema(description = "权限标识，最大 100 位，小写字母/数字开头，可含冒号、下划线、短横线，全局唯一，可空",
            example = "account:list", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 100, message = "权限标识长度不能超过 100 位")
    @Pattern(regexp = AdminConstants.PERM_CODE_REQUEST_REGEX, message = "权限标识格式不正确")
    private String perms;

    @Schema(description = "是否可见：1 可见，0 隐藏，默认 1", example = "1",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Min(value = 0, message = "可见状态只能为 0 或 1")
    @Max(value = 1, message = "可见状态只能为 0 或 1")
    private Integer visible;

    @Schema(description = "状态：1 启用，0 禁用，默认 1", example = "1",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Min(value = 0, message = "状态只能为 0 或 1")
    @Max(value = 1, message = "状态只能为 0 或 1")
    private Integer status;

    @Schema(description = "排序值，默认 0", example = "0", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private Integer sortOrder;
}
