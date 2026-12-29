package com.chenyie7.fox.service.admin.vo;

import com.chenyie7.fox.service.admin.entity.Menu;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 菜单/权限点信息。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString
@Schema(description = "菜单/权限点信息")
public class MenuVO {

    @Schema(description = "菜单ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long id;

    @Schema(description = "父菜单ID，0 表示根节点", example = "0", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long parentId;

    @Schema(description = "菜单名称", example = "账号管理", requiredMode = Schema.RequiredMode.REQUIRED)
    private String menuName;

    @Schema(description = "菜单类型：DIR 目录，MENU 菜单，BUTTON 按钮权限点", example = "MENU",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String menuType;

    @Schema(description = "路由路径，可空", example = "/admin/account",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String path;

    @Schema(description = "前端组件路径，可空", example = "admin/account/index",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String component;

    @Schema(description = "图标，可空", example = "user", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String icon;

    @Schema(description = "权限标识，可空", example = "account:list",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String perms;

    @Schema(description = "是否可见：1 可见，0 隐藏", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer visible;

    @Schema(description = "状态：1 启用，0 禁用", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer status;

    @Schema(description = "排序值", example = "0", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer sortOrder;

    @Schema(description = "创建时间", example = "2026-12-25T10:00:00", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime createTime;

    @Schema(description = "更新时间", example = "2026-12-25T10:00:00", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime updateTime;

    public static MenuVO from(Menu menu) {
        MenuVO vo = new MenuVO();
        vo.setId(menu.getId());
        vo.setParentId(menu.getParentId());
        vo.setMenuName(menu.getMenuName());
        vo.setMenuType(menu.getMenuType());
        vo.setPath(menu.getPath());
        vo.setComponent(menu.getComponent());
        vo.setIcon(menu.getIcon());
        vo.setPerms(menu.getPerms());
        vo.setVisible(menu.getVisible());
        vo.setStatus(menu.getStatus());
        vo.setSortOrder(menu.getSortOrder());
        vo.setCreateTime(menu.getCreateTime());
        vo.setUpdateTime(menu.getUpdateTime());
        return vo;
    }
}
