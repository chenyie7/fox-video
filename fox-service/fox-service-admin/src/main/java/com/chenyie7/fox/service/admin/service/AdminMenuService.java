package com.chenyie7.fox.service.admin.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCode;
import com.chenyie7.fox.service.admin.constant.AdminConstants;
import com.chenyie7.fox.service.admin.dto.MenuCreateRequest;
import com.chenyie7.fox.service.admin.dto.MenuUpdateRequest;
import com.chenyie7.fox.service.admin.entity.Menu;
import com.chenyie7.fox.service.admin.entity.RoleMenu;
import com.chenyie7.fox.service.admin.exception.AdminErrorCode;
import com.chenyie7.fox.service.admin.mapper.MenuMapper;
import com.chenyie7.fox.service.admin.mapper.RoleMenuMapper;
import com.chenyie7.fox.service.admin.security.AdminAccessGuard;
import com.chenyie7.fox.service.admin.vo.MenuRouteVO;
import com.chenyie7.fox.service.admin.vo.MenuTreeVO;
import com.chenyie7.fox.service.admin.vo.MenuVO;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 菜单与权限点管理服务：管理树维护与当前管理员可见路由树。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Service
@RequiredArgsConstructor
public class AdminMenuService {

    private static final int MAX_PARENT_DEPTH = 1000;

    private final MenuMapper menuMapper;

    private final RoleMenuMapper roleMenuMapper;

    private final AdminPermissionService adminPermissionService;

    private final AdminAccessGuard adminAccessGuard;

    /**
     * 查询完整菜单树（含按钮权限点）。
     */
    public List<MenuTreeVO> tree() {
        List<Menu> menus = menuMapper.selectList(Wrappers.<Menu>lambdaQuery()
                .orderByAsc(Menu::getSortOrder)
                .orderByAsc(Menu::getId));
        List<MenuTreeVO> ordered = new ArrayList<>(menus == null ? 0 : menus.size());
        if (menus != null) {
            for (Menu menu : menus) {
                if (menu == null || menu.getId() == null) {
                    continue;
                }
                ordered.add(MenuTreeVO.from(menu));
            }
        }
        return buildTree(ordered, MenuTreeVO::getId, MenuTreeVO::getParentId, MenuTreeVO::getChildren);
    }

    /**
     * 查询菜单详情。
     */
    public MenuVO detail(Long id) {
        return MenuVO.from(requireMenu(id));
    }

    /**
     * 创建菜单（仅超管）。
     */
    public MenuVO create(MenuCreateRequest request) {
        adminAccessGuard.requireCurrentSuperAdmin();
        String menuName = request.getMenuName().trim();
        if (menuName.isEmpty()) {
            throw new BizException(CommonErrorCode.BAD_REQUEST, "菜单名称不能为空");
        }
        String menuType = request.getMenuType();
        if (!AdminConstants.isValidMenuType(menuType)) {
            throw new BizException(AdminErrorCode.MENU_TYPE_INVALID);
        }
        validateStatusValue(request.getVisible(), "可见状态只能为 0 或 1");
        validateStatusValue(request.getStatus(), "状态只能为 0 或 1");
        Long parentId = request.getParentId() == null
                ? AdminConstants.ROOT_PARENT_ID : request.getParentId();
        validateParentForCreate(parentId);
        String perms = StringUtils.trimToNull(request.getPerms());
        validatePerms(perms);
        ensurePermsUnique(perms, null);
        Menu menu = new Menu();
        menu.setParentId(parentId);
        menu.setMenuName(menuName);
        menu.setMenuType(menuType);
        menu.setPath(StringUtils.trimToNull(request.getPath()));
        menu.setComponent(StringUtils.trimToNull(request.getComponent()));
        menu.setIcon(StringUtils.trimToNull(request.getIcon()));
        menu.setPerms(perms);
        menu.setVisible(request.getVisible() == null ? AdminConstants.VISIBLE : request.getVisible());
        menu.setStatus(request.getStatus() == null ? AdminConstants.ENABLED : request.getStatus());
        menu.setSortOrder(request.getSortOrder() == null
                ? AdminConstants.DEFAULT_SORT_ORDER : request.getSortOrder());
        menuMapper.insert(menu);
        adminPermissionService.evictSuperAdminCaches();
        return MenuVO.from(menu);
    }

    /**
     * 更新菜单（仅超管）。
     */
    public MenuVO update(MenuUpdateRequest request) {
        adminAccessGuard.requireCurrentSuperAdmin();
        Menu menu = requireMenu(request.getId());
        Menu update = new Menu();
        update.setId(menu.getId());
        LambdaUpdateWrapper<Menu> wrapper = Wrappers.<Menu>lambdaUpdate()
                .eq(Menu::getId, menu.getId());
        if (request.getMenuName() != null) {
            String menuName = request.getMenuName().trim();
            if (menuName.isEmpty()) {
                throw new BizException(CommonErrorCode.BAD_REQUEST, "菜单名称不能为空");
            }
            menu.setMenuName(menuName);
            update.setMenuName(menuName);
        }
        if (request.getMenuType() != null) {
            if (!AdminConstants.isValidMenuType(request.getMenuType())) {
                throw new BizException(AdminErrorCode.MENU_TYPE_INVALID);
            }
            menu.setMenuType(request.getMenuType());
            update.setMenuType(request.getMenuType());
        }
        if (request.getParentId() != null && !request.getParentId().equals(menu.getParentId())) {
            validateParentForUpdate(menu.getId(), request.getParentId());
            menu.setParentId(request.getParentId());
            update.setParentId(request.getParentId());
        }
        if (request.getPath() != null) {
            String path = StringUtils.trimToNull(request.getPath());
            menu.setPath(path);
            if (path == null) {
                wrapper.set(Menu::getPath, null);
            } else {
                update.setPath(path);
            }
        }
        if (request.getComponent() != null) {
            String component = StringUtils.trimToNull(request.getComponent());
            menu.setComponent(component);
            if (component == null) {
                wrapper.set(Menu::getComponent, null);
            } else {
                update.setComponent(component);
            }
        }
        if (request.getIcon() != null) {
            String icon = StringUtils.trimToNull(request.getIcon());
            menu.setIcon(icon);
            if (icon == null) {
                wrapper.set(Menu::getIcon, null);
            } else {
                update.setIcon(icon);
            }
        }
        if (request.getPerms() != null) {
            String perms = StringUtils.trimToNull(request.getPerms());
            validatePerms(perms);
            ensurePermsUnique(perms, menu.getId());
            menu.setPerms(perms);
            if (perms == null) {
                wrapper.set(Menu::getPerms, null);
            } else {
                update.setPerms(perms);
            }
        }
        validateStatusValue(request.getVisible(), "可见状态只能为 0 或 1");
        if (request.getVisible() != null) {
            menu.setVisible(request.getVisible());
            update.setVisible(request.getVisible());
        }
        validateStatusValue(request.getStatus(), "状态只能为 0 或 1");
        if (request.getStatus() != null) {
            menu.setStatus(request.getStatus());
            update.setStatus(request.getStatus());
        }
        if (request.getSortOrder() != null) {
            menu.setSortOrder(request.getSortOrder());
            update.setSortOrder(request.getSortOrder());
        }
        menuMapper.update(update, wrapper);
        adminPermissionService.evictCacheByMenuId(menu.getId());
        return MenuVO.from(menu);
    }

    /**
     * 删除菜单（仅超管）：有子节点不可删除，同时清理角色菜单关联并刷新缓存。
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        adminAccessGuard.requireCurrentSuperAdmin();
        requireMenu(id);
        Long children = menuMapper.selectCount(Wrappers.<Menu>lambdaQuery()
                .eq(Menu::getParentId, id));
        if (children != null && children > 0) {
            throw new BizException(AdminErrorCode.MENU_HAS_CHILDREN);
        }
        adminPermissionService.evictCacheByMenuId(id);
        roleMenuMapper.delete(Wrappers.<RoleMenu>lambdaQuery()
                .eq(RoleMenu::getMenuId, id));
        menuMapper.deleteById(id);
    }

    /**
     * 查询管理员可见菜单路由树：超管返回全部启用可见目录/菜单，其余按启用角色关联过滤。
     */
    public List<MenuRouteVO> routes(Long adminId) {
        List<Menu> menus = menuMapper.selectList(Wrappers.<Menu>lambdaQuery()
                .eq(Menu::getStatus, AdminConstants.ENABLED)
                .eq(Menu::getVisible, AdminConstants.VISIBLE)
                .in(Menu::getMenuType, AdminConstants.MENU_TYPE_DIR, AdminConstants.MENU_TYPE_MENU)
                .orderByAsc(Menu::getSortOrder)
                .orderByAsc(Menu::getId));
        List<Menu> visibleMenus = new ArrayList<>(menus == null ? 0 : menus.size());
        if (menus != null) {
            for (Menu menu : menus) {
                if (menu == null || menu.getId() == null) {
                    continue;
                }
                if (!isEnabled(menu.getStatus()) || !isVisible(menu.getVisible())) {
                    continue;
                }
                if (!isRouteType(menu.getMenuType())) {
                    continue;
                }
                visibleMenus.add(menu);
            }
        }
        if (visibleMenus.isEmpty()) {
            return Collections.emptyList();
        }
        boolean superAdmin = adminPermissionService.isSuperAdmin(adminId);
        if (!superAdmin) {
            List<Long> roleIds = adminPermissionService.getEnabledRoleIds(adminId);
            if (roleIds == null || roleIds.isEmpty()) {
                return Collections.emptyList();
            }
            List<RoleMenu> links = roleMenuMapper.selectList(Wrappers.<RoleMenu>lambdaQuery()
                    .in(RoleMenu::getRoleId, roleIds));
            Set<Long> allowedMenuIds = new HashSet<>(links == null ? 0 : links.size() * 2);
            if (links != null) {
                for (RoleMenu link : links) {
                    if (link != null && link.getMenuId() != null) {
                        allowedMenuIds.add(link.getMenuId());
                    }
                }
            }
            List<Menu> allowedMenus = new ArrayList<>(visibleMenus.size());
            for (Menu menu : visibleMenus) {
                if (allowedMenuIds.contains(menu.getId())) {
                    allowedMenus.add(menu);
                }
            }
            if (allowedMenus.isEmpty()) {
                return Collections.emptyList();
            }
            visibleMenus = allowedMenus;
        }
        List<MenuRouteVO> ordered = new ArrayList<>(visibleMenus.size());
        for (Menu menu : visibleMenus) {
            ordered.add(MenuRouteVO.from(menu));
        }
        return buildTree(ordered, MenuRouteVO::getId, MenuRouteVO::getParentId, MenuRouteVO::getChildren);
    }

    private Menu requireMenu(Long id) {
        if (id == null) {
            throw new BizException(AdminErrorCode.MENU_NOT_FOUND);
        }
        Menu menu = menuMapper.selectById(id);
        if (menu == null) {
            throw new BizException(AdminErrorCode.MENU_NOT_FOUND);
        }
        return menu;
    }

    private void validateParentForCreate(Long parentId) {
        if (parentId == AdminConstants.ROOT_PARENT_ID) {
            return;
        }
        if (parentId < AdminConstants.ROOT_PARENT_ID) {
            throw new BizException(AdminErrorCode.MENU_PARENT_NOT_FOUND);
        }
        Menu parent = menuMapper.selectById(parentId);
        if (parent == null) {
            throw new BizException(AdminErrorCode.MENU_PARENT_NOT_FOUND);
        }
        if (AdminConstants.MENU_TYPE_BUTTON.equals(parent.getMenuType())) {
            throw new BizException(AdminErrorCode.MENU_PARENT_INVALID);
        }
    }

    private void validateParentForUpdate(Long menuId, Long parentId) {
        if (parentId == AdminConstants.ROOT_PARENT_ID) {
            return;
        }
        if (parentId < AdminConstants.ROOT_PARENT_ID) {
            throw new BizException(AdminErrorCode.MENU_PARENT_NOT_FOUND);
        }
        Long cursor = parentId;
        boolean directParent = true;
        int depth = 0;
        while (cursor != null && cursor != AdminConstants.ROOT_PARENT_ID) {
            if (cursor.equals(menuId)) {
                throw new BizException(AdminErrorCode.MENU_PARENT_CYCLE);
            }
            Menu parent = menuMapper.selectById(cursor);
            if (parent == null) {
                if (directParent) {
                    throw new BizException(AdminErrorCode.MENU_PARENT_NOT_FOUND);
                }
                break;
            }
            if (directParent && AdminConstants.MENU_TYPE_BUTTON.equals(parent.getMenuType())) {
                throw new BizException(AdminErrorCode.MENU_PARENT_INVALID);
            }
            directParent = false;
            cursor = parent.getParentId();
            depth++;
            if (depth > MAX_PARENT_DEPTH) {
                throw new BizException(AdminErrorCode.MENU_PARENT_CYCLE);
            }
        }
    }

    private void ensurePermsUnique(String perms, Long excludeId) {
        if (perms == null) {
            return;
        }
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Menu> wrapper =
                Wrappers.<Menu>lambdaQuery().eq(Menu::getPerms, perms);
        if (excludeId != null) {
            wrapper.ne(Menu::getId, excludeId);
        }
        Long count = menuMapper.selectCount(wrapper);
        if (count != null && count > 0) {
            throw new BizException(AdminErrorCode.MENU_PERMS_EXISTS);
        }
    }

    private static void validatePerms(String perms) {
        if (perms != null && !perms.matches(AdminConstants.PERM_CODE_REGEX)) {
            throw new BizException(CommonErrorCode.BAD_REQUEST, "权限标识格式不正确");
        }
    }

    private static <T> List<T> buildTree(List<T> ordered, Function<T, Long> idGetter,
                                         Function<T, Long> parentIdGetter,
                                         Function<T, List<T>> childrenGetter) {
        Map<Long, T> nodeMap = new LinkedHashMap<>(ordered.size() * 2);
        for (T node : ordered) {
            nodeMap.put(idGetter.apply(node), node);
        }
        List<T> roots = new ArrayList<>(ordered.size());
        for (T node : ordered) {
            Long parentId = parentIdGetter.apply(node);
            T parent = parentId == null ? null : nodeMap.get(parentId);
            if (parentId == null || parentId == AdminConstants.ROOT_PARENT_ID || parent == null) {
                roots.add(node);
            } else {
                childrenGetter.apply(parent).add(node);
            }
        }
        return roots;
    }

    private static void validateStatusValue(Integer value, String message) {
        if (value != null && !AdminConstants.isValidStatus(value)) {
            throw new BizException(CommonErrorCode.BAD_REQUEST, message);
        }
    }

    private static boolean isRouteType(String menuType) {
        return AdminConstants.MENU_TYPE_DIR.equals(menuType)
                || AdminConstants.MENU_TYPE_MENU.equals(menuType);
    }

    private static boolean isEnabled(Integer status) {
        return status != null && status == AdminConstants.ENABLED;
    }

    private static boolean isVisible(Integer visible) {
        return visible != null && visible == AdminConstants.VISIBLE;
    }

}
