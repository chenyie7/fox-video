package com.chenyie7.fox.service.admin.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCode;
import com.chenyie7.fox.service.admin.constant.AdminConstants;
import com.chenyie7.fox.service.admin.dto.RoleAssignMenuRequest;
import com.chenyie7.fox.service.admin.dto.RoleCreateRequest;
import com.chenyie7.fox.service.admin.dto.RoleUpdateRequest;
import com.chenyie7.fox.service.admin.entity.AdminRole;
import com.chenyie7.fox.service.admin.entity.Menu;
import com.chenyie7.fox.service.admin.entity.Role;
import com.chenyie7.fox.service.admin.entity.RoleMenu;
import com.chenyie7.fox.service.admin.exception.AdminErrorCode;
import com.chenyie7.fox.service.admin.mapper.AdminRoleMapper;
import com.chenyie7.fox.service.admin.mapper.MenuMapper;
import com.chenyie7.fox.service.admin.mapper.RoleMapper;
import com.chenyie7.fox.service.admin.mapper.RoleMenuMapper;
import com.chenyie7.fox.service.admin.security.AdminAccessGuard;
import com.chenyie7.fox.service.admin.vo.RoleDetailVO;
import com.chenyie7.fox.service.admin.vo.RoleVO;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 角色管理服务：角色增删改查、菜单分配与启停。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Service
@RequiredArgsConstructor
public class AdminRoleService {

    private final RoleMapper roleMapper;

    private final MenuMapper menuMapper;

    private final AdminRoleMapper adminRoleMapper;

    private final RoleMenuMapper roleMenuMapper;

    private final AdminPermissionService adminPermissionService;

    private final AdminAccessGuard adminAccessGuard;

    /**
     * 查询全部角色。
     */
    public List<RoleVO> list() {
        List<Role> roles = roleMapper.selectList(Wrappers.<Role>lambdaQuery()
                .orderByAsc(Role::getSortOrder)
                .orderByAsc(Role::getId));
        List<RoleVO> vos = new ArrayList<>(roles == null ? 0 : roles.size());
        if (roles != null) {
            for (Role role : roles) {
                if (role != null) {
                    vos.add(RoleVO.from(role));
                }
            }
        }
        return vos;
    }

    /**
     * 查询角色详情（含已分配菜单 ID）。
     */
    public RoleDetailVO detail(Long id) {
        Role role = requireRole(id);
        List<RoleMenu> links = roleMenuMapper.selectList(Wrappers.<RoleMenu>lambdaQuery()
                .eq(RoleMenu::getRoleId, id)
                .orderByAsc(RoleMenu::getMenuId));
        List<Long> menuIds = new ArrayList<>(links == null ? 0 : links.size());
        if (links != null) {
            Set<Long> distinct = new TreeSet<>();
            for (RoleMenu link : links) {
                if (link != null && link.getMenuId() != null) {
                    distinct.add(link.getMenuId());
                }
            }
            menuIds.addAll(distinct);
        }
        return RoleDetailVO.from(role, menuIds);
    }

    /**
     * 创建角色，可选同时分配菜单。
     */
    @Transactional(rollbackFor = Exception.class)
    public RoleVO create(RoleCreateRequest request) {
        String roleCode = request.getRoleCode().trim();
        if (roleCode.isEmpty()) {
            throw new BizException(CommonErrorCode.BAD_REQUEST, "角色编码不能为空");
        }
        if (!roleCode.matches(AdminConstants.ROLE_CODE_REGEX)) {
            throw new BizException(CommonErrorCode.BAD_REQUEST, "角色编码格式不正确");
        }
        String roleName = request.getRoleName().trim();
        if (roleName.isEmpty()) {
            throw new BizException(CommonErrorCode.BAD_REQUEST, "角色名称不能为空");
        }
        if (AdminConstants.SUPER_ADMIN_ROLE_CODE.equals(roleCode)) {
            throw new BizException(AdminErrorCode.ROLE_CODE_EXISTS);
        }
        Role existing = roleMapper.selectOne(Wrappers.<Role>lambdaQuery()
                .eq(Role::getRoleCode, roleCode));
        if (existing != null) {
            throw new BizException(AdminErrorCode.ROLE_CODE_EXISTS);
        }
        List<Long> menuIds = distinctMenuIds(request.getMenuIds());
        Map<Long, Menu> menus = loadAndValidateMenus(menuIds);
        checkGrantable(menus);
        Role role = new Role();
        role.setRoleCode(roleCode);
        role.setRoleName(roleName);
        role.setDescription(StringUtils.trimToNull(request.getDescription()));
        role.setStatus(AdminConstants.ENABLED);
        role.setIsBuiltin(AdminConstants.NOT_BUILTIN);
        role.setSortOrder(request.getSortOrder() == null
                ? AdminConstants.DEFAULT_SORT_ORDER : request.getSortOrder());
        role.setDataScope(normalizeDataScope(request.getDataScope()));
        roleMapper.insert(role);
        if (!menuIds.isEmpty()) {
            replaceRoleMenus(role.getId(), menuIds);
        }
        return RoleVO.from(role);
    }

    /**
     * 更新角色基础信息，提供 menuIds 时同步更新角色菜单。
     */
    @Transactional(rollbackFor = Exception.class)
    public RoleVO update(RoleUpdateRequest request) {
        Role role = requireRole(request.getId());
        requireNotBuiltin(role);
        Role update = new Role();
        update.setId(role.getId());
        LambdaUpdateWrapper<Role> wrapper = Wrappers.<Role>lambdaUpdate()
                .eq(Role::getId, role.getId());
        if (request.getRoleName() != null) {
            String roleName = request.getRoleName().trim();
            if (roleName.isEmpty()) {
                throw new BizException(CommonErrorCode.BAD_REQUEST, "角色名称不能为空");
            }
            role.setRoleName(roleName);
            update.setRoleName(roleName);
        }
        if (request.getDescription() != null) {
            String description = StringUtils.trimToNull(request.getDescription());
            role.setDescription(description);
            if (description == null) {
                wrapper.set(Role::getDescription, null);
            } else {
                update.setDescription(description);
            }
        }
        if (request.getSortOrder() != null) {
            role.setSortOrder(request.getSortOrder());
            update.setSortOrder(request.getSortOrder());
        }
        if (request.getDataScope() != null && !request.getDataScope().trim().isEmpty()) {
            String dataScope = request.getDataScope().trim();
            role.setDataScope(dataScope);
            update.setDataScope(dataScope);
        }
        List<Long> menuIds = null;
        if (request.getMenuIds() != null) {
            menuIds = distinctMenuIds(request.getMenuIds());
            Map<Long, Menu> menus = loadAndValidateMenus(menuIds);
            checkGrantable(menus);
        }
        roleMapper.update(update, wrapper);
        if (menuIds != null) {
            replaceRoleMenus(role.getId(), menuIds);
        }
        adminPermissionService.evictCacheByRoleId(role.getId());
        return RoleVO.from(role);
    }

    /**
     * 删除角色：内置角色不可删除，已分配给管理员的角色不可删除。
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Role role = requireRole(id);
        requireNotBuiltin(role);
        Long assigned = adminRoleMapper.selectCount(Wrappers.<AdminRole>lambdaQuery()
                .eq(AdminRole::getRoleId, id));
        if (assigned != null && assigned > 0) {
            throw new BizException(AdminErrorCode.ROLE_IN_USE);
        }
        roleMenuMapper.delete(Wrappers.<RoleMenu>lambdaQuery()
                .eq(RoleMenu::getRoleId, id));
        roleMapper.deleteById(id);
        adminPermissionService.evictCacheByRoleId(id);
    }

    /**
     * 给角色分配菜单，非超管只能授予自己已拥有的权限。
     */
    @Transactional(rollbackFor = Exception.class)
    public void assignMenu(RoleAssignMenuRequest request) {
        Role role = requireRole(request.getRoleId());
        requireNotBuiltin(role);
        List<Long> menuIds = distinctMenuIds(request.getMenuIds());
        Map<Long, Menu> menus = loadAndValidateMenus(menuIds);
        checkGrantable(menus);
        replaceRoleMenus(role.getId(), menuIds);
        adminPermissionService.evictCacheByRoleId(role.getId());
    }

    /**
     * 启用角色。
     */
    public void enable(Long id) {
        updateStatus(id, AdminConstants.ENABLED);
    }

    /**
     * 禁用角色。
     */
    public void disable(Long id) {
        updateStatus(id, AdminConstants.DISABLED);
    }

    private void updateStatus(Long id, int status) {
        Role role = requireRole(id);
        requireNotBuiltin(role);
        Role update = new Role();
        update.setId(id);
        update.setStatus(status);
        roleMapper.updateById(update);
        adminPermissionService.evictCacheByRoleId(id);
    }

    private Role requireRole(Long id) {
        if (id == null) {
            throw new BizException(AdminErrorCode.ROLE_NOT_FOUND);
        }
        Role role = roleMapper.selectById(id);
        if (role == null) {
            throw new BizException(AdminErrorCode.ROLE_NOT_FOUND);
        }
        return role;
    }

    private void requireNotBuiltin(Role role) {
        boolean builtin = role.getIsBuiltin() != null && role.getIsBuiltin() == AdminConstants.BUILTIN;
        if (builtin || AdminConstants.SUPER_ADMIN_ROLE_CODE.equals(role.getRoleCode())) {
            throw new BizException(AdminErrorCode.ROLE_BUILTIN);
        }
    }

    private List<Long> distinctMenuIds(List<Long> menuIds) {
        if (menuIds == null || menuIds.isEmpty()) {
            return Collections.emptyList();
        }
        if (menuIds.size() > AdminConstants.MAX_BATCH_SIZE) {
            throw new BizException(CommonErrorCode.BAD_REQUEST,
                    "菜单数量不能超过 " + AdminConstants.MAX_BATCH_SIZE + " 个");
        }
        Set<Long> distinct = new LinkedHashSet<>(menuIds.size());
        for (Long menuId : menuIds) {
            if (menuId == null) {
                throw new BizException(AdminErrorCode.MENU_NOT_FOUND);
            }
            distinct.add(menuId);
        }
        return new ArrayList<>(distinct);
    }

    private Map<Long, Menu> loadAndValidateMenus(List<Long> menuIds) {
        Map<Long, Menu> menuMap = new LinkedHashMap<>(menuIds.size() * 2);
        if (menuIds.isEmpty()) {
            return menuMap;
        }
        List<Menu> menus = menuMapper.selectBatchIds(menuIds);
        if (menus != null) {
            for (Menu menu : menus) {
                if (menu != null && menu.getId() != null) {
                    menuMap.put(menu.getId(), menu);
                }
            }
        }
        for (Long menuId : menuIds) {
            if (!menuMap.containsKey(menuId)) {
                throw new BizException(AdminErrorCode.MENU_NOT_FOUND);
            }
        }
        return menuMap;
    }

    private void checkGrantable(Map<Long, Menu> menus) {
        if (menus == null || menus.isEmpty()) {
            return;
        }
        if (adminAccessGuard.isCurrentSuperAdmin()) {
            return;
        }
        Long actorId = adminAccessGuard.currentAdminId();
        Set<String> ownedPerms = new HashSet<>(adminPermissionService.getPermissionCodes(actorId));
        for (Menu menu : menus.values()) {
            String perm = menu.getPerms();
            if (perm != null && !perm.trim().isEmpty() && !ownedPerms.contains(perm.trim())) {
                throw new BizException(CommonErrorCode.FORBIDDEN, "无权授予未拥有的权限: " + perm.trim());
            }
        }
    }

    private void replaceRoleMenus(Long roleId, List<Long> menuIds) {
        roleMenuMapper.delete(Wrappers.<RoleMenu>lambdaQuery()
                .eq(RoleMenu::getRoleId, roleId));
        if (menuIds == null || menuIds.isEmpty()) {
            return;
        }
        List<RoleMenu> links = new ArrayList<>(menuIds.size());
        for (Long menuId : menuIds) {
            RoleMenu link = new RoleMenu();
            link.setRoleId(roleId);
            link.setMenuId(menuId);
            links.add(link);
        }
        roleMenuMapper.insert(links);
    }

    private static String normalizeDataScope(String dataScope) {
        if (dataScope == null || dataScope.trim().isEmpty()) {
            return AdminConstants.DEFAULT_DATA_SCOPE;
        }
        return dataScope.trim();
    }

}
