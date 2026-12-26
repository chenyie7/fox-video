package com.chenyie7.fox.service.admin.vo;

import com.chenyie7.fox.service.admin.entity.Menu;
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
public class MenuRouteVO {

    private Long id;

    private Long parentId;

    private String menuName;

    private String menuType;

    private String path;

    private String component;

    private String icon;

    private Integer sortOrder;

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
