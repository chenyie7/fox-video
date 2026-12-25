package com.chenyie7.fox.service.admin.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.chenyie7.fox.service.admin.constant.AdminConstants;
import com.chenyie7.fox.service.admin.entity.AdminRole;
import com.chenyie7.fox.service.admin.entity.Menu;
import com.chenyie7.fox.service.admin.entity.Role;
import com.chenyie7.fox.service.admin.entity.RoleMenu;
import com.chenyie7.fox.service.admin.mapper.AdminRoleMapper;
import com.chenyie7.fox.service.admin.mapper.MenuMapper;
import com.chenyie7.fox.service.admin.mapper.RoleMapper;
import com.chenyie7.fox.service.admin.mapper.RoleMenuMapper;
import com.chenyie7.fox.service.admin.security.AdminAuthCache;
import com.chenyie7.fox.service.admin.security.AdminAuthSnapshot;
import com.chenyie7.fox.service.admin.security.AfterCommitExecutor;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 管理端权限解析与缓存服务：汇总管理员启用角色对应的菜单权限码。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminPermissionService {

    private final AdminAuthCache adminAuthCache;

    private final AdminRoleMapper adminRoleMapper;

    private final RoleMapper roleMapper;

    private final RoleMenuMapper roleMenuMapper;

    private final MenuMapper menuMapper;

    /**
     * 获取管理员启用角色编码列表。
     */
    public List<String> getRoleCodes(Long adminId) {
        return getSnapshot(adminId).getRoles();
    }

    /**
     * 获取管理员权限码列表。
     */
    public List<String> getPermissionCodes(Long adminId) {
        return getSnapshot(adminId).getPerms();
    }

    /**
     * 获取管理员鉴权快照，优先读取缓存，未命中时回源并写入缓存。
     */
    public AdminAuthSnapshot getSnapshot(Long adminId) {
        if (adminId == null) {
            return new AdminAuthSnapshot(Collections.emptyList(), Collections.emptyList());
        }
        AdminAuthSnapshot cached = adminAuthCache.get(adminId);
        if (cached != null) {
            return cached;
        }
        AdminAuthSnapshot loaded = loadSnapshot(adminId);
        adminAuthCache.put(adminId, loaded);
        return loaded;
    }

    /**
     * 获取指定角色关联菜单的全部权限码（不区分角色、菜单状态，用于授予前校验）。
     */
    public List<String> getPermissionCodesByRoleIds(List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<RoleMenu> links = roleMenuMapper.selectList(Wrappers.<RoleMenu>lambdaQuery()
                .in(RoleMenu::getRoleId, roleIds));
        if (links == null || links.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> menuIds = new LinkedHashSet<>(links.size());
        for (RoleMenu link : links) {
            if (link != null && link.getMenuId() != null) {
                menuIds.add(link.getMenuId());
            }
        }
        if (menuIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<Menu> menus = menuMapper.selectList(Wrappers.<Menu>lambdaQuery()
                .in(Menu::getId, menuIds)
                .orderByAsc(Menu::getSortOrder)
                .orderByAsc(Menu::getId));
        return collectAllPerms(menus);
    }

    /**
     * 管理员是否拥有超级管理员角色。
     */
    public boolean isSuperAdmin(Long adminId) {
        return adminId != null && getRoleCodes(adminId).contains(AdminConstants.SUPER_ADMIN_ROLE_CODE);
    }

    /**
     * 获取管理员启用状态的角色 ID 列表。
     */
    public List<Long> getEnabledRoleIds(Long adminId) {
        if (adminId == null) {
            return Collections.emptyList();
        }
        List<Role> roles = loadEnabledRoles(adminId);
        List<Long> roleIds = new ArrayList<>(roles.size());
        for (Role role : roles) {
            roleIds.add(role.getId());
        }
        return roleIds;
    }

    /**
     * 清理指定管理员鉴权缓存。
     */
    public void evictCache(Long adminId) {
        if (adminId == null) {
            return;
        }
        evictCachesAfterCommit(Collections.singleton(adminId));
    }

    /**
     * 清理拥有指定角色的所有管理员鉴权缓存。
     */
    public void evictCacheByRoleId(Long roleId) {
        if (roleId == null) {
            return;
        }
        evictCacheByRoleIds(Collections.singleton(roleId));
    }

    /**
     * 菜单变更时清理受影响角色（包括超级管理员）下管理员的鉴权缓存。
     */
    public void evictCacheByMenuId(Long menuId) {
        if (menuId == null) {
            return;
        }
        List<RoleMenu> links = roleMenuMapper.selectList(Wrappers.<RoleMenu>lambdaQuery()
                .eq(RoleMenu::getMenuId, menuId));
        Set<Long> roleIds = new HashSet<>(links == null ? 0 : links.size() * 2 + 1);
        if (links != null) {
            for (RoleMenu link : links) {
                if (link != null && link.getRoleId() != null) {
                    roleIds.add(link.getRoleId());
                }
            }
        }
        Role superAdminRole = findSuperAdminRole();
        if (superAdminRole != null && superAdminRole.getId() != null) {
            roleIds.add(superAdminRole.getId());
        }
        evictCacheByRoleIds(roleIds);
    }

    /**
     * 清理全部超级管理员的鉴权缓存（超管权限依赖所有启用菜单，菜单新增时调用）。
     */
    public void evictSuperAdminCaches() {
        Role superAdminRole = findSuperAdminRole();
        if (superAdminRole != null && superAdminRole.getId() != null) {
            evictCacheByRoleId(superAdminRole.getId());
        }
    }

    private void evictCacheByRoleIds(Set<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return;
        }
        List<AdminRole> links = adminRoleMapper.selectList(Wrappers.<AdminRole>lambdaQuery()
                .in(AdminRole::getRoleId, roleIds));
        if (links == null || links.isEmpty()) {
            return;
        }
        Set<Long> adminIds = new HashSet<>(links.size());
        for (AdminRole link : links) {
            if (link != null && link.getAdminId() != null) {
                adminIds.add(link.getAdminId());
            }
        }
        evictCachesAfterCommit(adminIds);
    }

    private void evictCachesAfterCommit(Set<Long> adminIds) {
        if (adminIds == null || adminIds.isEmpty()) {
            return;
        }
        Set<Long> snapshot = new LinkedHashSet<>(adminIds);
        AfterCommitExecutor.execute(() -> {
            for (Long adminId : snapshot) {
                try {
                    adminAuthCache.evict(adminId);
                } catch (RuntimeException ex) {
                    log.error("evict admin auth cache failed, adminId={}", adminId, ex);
                }
            }
        });
    }

    private Role findSuperAdminRole() {
        return roleMapper.selectOne(Wrappers.<Role>lambdaQuery()
                .eq(Role::getRoleCode, AdminConstants.SUPER_ADMIN_ROLE_CODE));
    }

    private AdminAuthSnapshot loadSnapshot(Long adminId) {
        List<Role> enabledRoles = loadEnabledRoles(adminId);
        List<String> roleCodes = new ArrayList<>(enabledRoles.size());
        List<Long> enabledRoleIds = new ArrayList<>(enabledRoles.size());
        for (Role role : enabledRoles) {
            if (role.getRoleCode() != null && !role.getRoleCode().isEmpty()) {
                roleCodes.add(role.getRoleCode());
            }
            enabledRoleIds.add(role.getId());
        }
        List<String> perms;
        if (roleCodes.contains(AdminConstants.SUPER_ADMIN_ROLE_CODE)) {
            perms = loadAllEnabledPerms();
        } else {
            perms = loadPermsByRoleIds(enabledRoleIds);
        }
        return new AdminAuthSnapshot(distinct(roleCodes), perms);
    }

    private List<Role> loadEnabledRoles(Long adminId) {
        List<AdminRole> links = adminRoleMapper.selectList(Wrappers.<AdminRole>lambdaQuery()
                .eq(AdminRole::getAdminId, adminId));
        if (links == null || links.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> roleIds = new LinkedHashSet<>(links.size());
        for (AdminRole link : links) {
            if (link != null && link.getRoleId() != null) {
                roleIds.add(link.getRoleId());
            }
        }
        if (roleIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<Role> roles = roleMapper.selectList(Wrappers.<Role>lambdaQuery()
                .in(Role::getId, roleIds)
                .eq(Role::getStatus, AdminConstants.ENABLED)
                .orderByAsc(Role::getSortOrder)
                .orderByAsc(Role::getId));
        if (roles == null || roles.isEmpty()) {
            return Collections.emptyList();
        }
        List<Role> enabled = new ArrayList<>(roles.size());
        for (Role role : roles) {
            if (role != null && isEnabled(role.getStatus()) && role.getId() != null) {
                enabled.add(role);
            }
        }
        return enabled;
    }

    private List<String> loadAllEnabledPerms() {
        List<Menu> menus = menuMapper.selectList(Wrappers.<Menu>lambdaQuery()
                .eq(Menu::getStatus, AdminConstants.ENABLED)
                .orderByAsc(Menu::getSortOrder)
                .orderByAsc(Menu::getId));
        return collectPerms(menus);
    }

    private List<String> loadPermsByRoleIds(List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<RoleMenu> links = roleMenuMapper.selectList(Wrappers.<RoleMenu>lambdaQuery()
                .in(RoleMenu::getRoleId, roleIds));
        if (links == null || links.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> menuIds = new LinkedHashSet<>(links.size());
        for (RoleMenu link : links) {
            if (link != null && link.getMenuId() != null) {
                menuIds.add(link.getMenuId());
            }
        }
        if (menuIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<Menu> menus = menuMapper.selectList(Wrappers.<Menu>lambdaQuery()
                .in(Menu::getId, menuIds)
                .eq(Menu::getStatus, AdminConstants.ENABLED)
                .orderByAsc(Menu::getSortOrder)
                .orderByAsc(Menu::getId));
        return collectPerms(menus);
    }

    private List<String> collectPerms(List<Menu> menus) {
        if (menus == null || menus.isEmpty()) {
            return Collections.emptyList();
        }
        Set<String> perms = new LinkedHashSet<>(menus.size());
        for (Menu menu : menus) {
            if (menu == null || !isEnabled(menu.getStatus())) {
                continue;
            }
            String perm = menu.getPerms();
            if (perm != null && !perm.trim().isEmpty()) {
                perms.add(perm.trim());
            }
        }
        return new ArrayList<>(perms);
    }

    private List<String> collectAllPerms(List<Menu> menus) {
        if (menus == null || menus.isEmpty()) {
            return Collections.emptyList();
        }
        Set<String> perms = new LinkedHashSet<>(menus.size());
        for (Menu menu : menus) {
            if (menu == null) {
                continue;
            }
            String perm = menu.getPerms();
            if (perm != null && !perm.trim().isEmpty()) {
                perms.add(perm.trim());
            }
        }
        return new ArrayList<>(perms);
    }

    private static boolean isEnabled(Integer status) {
        return status != null && status == AdminConstants.ENABLED;
    }

    private static List<String> distinct(List<String> values) {
        return new ArrayList<>(new LinkedHashSet<>(values));
    }
}
