package com.chenyie7.fox.service.admin.dto;

import com.chenyie7.fox.service.admin.constant.AdminConstants;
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
public class MenuCreateRequest {

    private Long parentId;

    @NotBlank(message = "菜单名称不能为空")
    @Size(max = 50, message = "菜单名称长度不能超过 50 位")
    private String menuName;

    @NotBlank(message = "菜单类型不能为空")
    @Pattern(regexp = "^(DIR|MENU|BUTTON)$", message = "菜单类型不正确")
    private String menuType;

    @Size(max = 200, message = "路由路径长度不能超过 200 位")
    private String path;

    @Size(max = 200, message = "组件路径长度不能超过 200 位")
    private String component;

    @Size(max = 100, message = "图标长度不能超过 100 位")
    private String icon;

    @Size(max = 100, message = "权限标识长度不能超过 100 位")
    @Pattern(regexp = AdminConstants.PERM_CODE_REQUEST_REGEX, message = "权限标识格式不正确")
    private String perms;

    @Min(value = 0, message = "可见状态只能为 0 或 1")
    @Max(value = 1, message = "可见状态只能为 0 或 1")
    private Integer visible;

    @Min(value = 0, message = "状态只能为 0 或 1")
    @Max(value = 1, message = "状态只能为 0 或 1")
    private Integer status;

    private Integer sortOrder;
}
