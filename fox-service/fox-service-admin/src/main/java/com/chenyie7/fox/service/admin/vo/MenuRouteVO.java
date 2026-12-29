package com.chenyie7.fox.service.admin.vo;

import com.chenyie7.fox.service.admin.entity.Menu;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 当前管理员可见菜单路由树节点。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString
@Schema(description = "当前管理员可见菜单路由树节点")
public class MenuRouteVO {

    @Schema(description = "菜单ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long id;

    @Schema(description = "父菜单ID，0 表示根节点", example = "0", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long parentId;

    @Schema(description = "菜单名称", example = "账号管理", requiredMode = Schema.RequiredMode.REQUIRED)
    private String menuName;

    @Schema(description = "菜单类型：DIR 目录，MENU 菜单", example = "MENU",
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

    @Schema(description = "排序值", example = "0", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer sortOrder;

    @Schema(description = "子菜单列表，无子节点时为空数组", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<MenuRouteVO> children;

    public static MenuRouteVO from(Menu menu) {
        MenuRouteVO vo = new MenuRouteVO();
        vo.setId(menu.getId());
        vo.setParentId(menu.getParentId());
        vo.setMenuName(menu.getMenuName());
        vo.setMenuType(menu.getMenuType());
        vo.setPath(menu.getPath());
        vo.setComponent(menu.getComponent());
        vo.setIcon(menu.getIcon());
        vo.setSortOrder(menu.getSortOrder());
        vo.setChildren(new ArrayList<>());
        return vo;
    }
}
