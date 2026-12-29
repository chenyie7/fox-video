package com.chenyie7.fox.service.admin.vo;

import com.chenyie7.fox.service.admin.entity.Menu;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 菜单管理树节点。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString(callSuper = true)
@Schema(description = "菜单管理树节点，包含基础菜单信息及子节点")
public class MenuTreeVO extends MenuVO {

    @Schema(description = "子菜单列表，无子节点时为空数组", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<MenuTreeVO> children;

    public static MenuTreeVO from(Menu menu) {
        MenuTreeVO vo = new MenuTreeVO();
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
        vo.setChildren(new ArrayList<>());
        return vo;
    }
}
