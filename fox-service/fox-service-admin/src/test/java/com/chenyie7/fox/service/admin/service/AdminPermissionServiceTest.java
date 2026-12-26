package com.chenyie7.fox.service.admin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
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
import java.util.Collections;
import java.util.List;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * AdminPermissionServiceTest。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@ExtendWith(MockitoExtension.class)
class AdminPermissionServiceTest {

    @Mock
    private AdminAuthCache adminAuthCache;

    @Mock
    private AdminRoleMapper adminRoleMapper;

    @Mock
    private RoleMapper roleMapper;

    @Mock
    private RoleMenuMapper roleMenuMapper;

    @Mock
    private MenuMapper menuMapper;

    private AdminPermissionService service;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, AdminRole.class);
        TableInfoHelper.initTableInfo(assistant, Role.class);
        TableInfoHelper.initTableInfo(assistant, RoleMenu.class);
        TableInfoHelper.initTableInfo(assistant, Menu.class);
    }

    @BeforeEach
    void setUp() {
        service = new AdminPermissionService(adminAuthCache, adminRoleMapper, roleMapper,
                roleMenuMapper, menuMapper);
    }

    @Test
    void shouldReturnCachedSnapshotWithoutQueryingDatabaseWhenCacheHit() {
        AdminAuthSnapshot cached = new AdminAuthSnapshot(List.of("operator"), List.of("account:list"));
        when(adminAuthCache.get(5L)).thenReturn(cached);

        AdminAuthSnapshot snapshot = service.getSnapshot(5L);

        assertEquals(List.of("operator"), snapshot.getRoles());
        assertEquals(List.of("account:list"), snapshot.getPerms());
        verifyNoInteractions(adminRoleMapper, roleMapper, roleMenuMapper, menuMapper);
        verify(adminAuthCache, never()).put(eq(5L), any());
    }

    @Test
    void shouldLoadEnabledRolePermsAndCacheWhenCacheMiss() {
        when(adminAuthCache.get(5L)).thenReturn(null);
        when(adminRoleMapper.selectList(any())).thenReturn(List.of(link(5L, 10L), link(5L, 11L)));
        when(roleMapper.selectList(any())).thenReturn(List.of(
                role(10L, "operator", 1, 1),
                role(11L, "disabled_role", 0, 2)));
        when(roleMenuMapper.selectList(any())).thenReturn(List.of(
                roleMenu(10L, 100L), roleMenu(10L, 101L), roleMenu(10L, 102L), roleMenu(10L, 103L)));
        when(menuMapper.selectList(any())).thenReturn(List.of(
                menu(100L, "account:list", 1, 1),
                menu(101L, "account:list", 1, 2),
                menu(102L, "x:y", 0, 3),
                menu(103L, "  ", 1, 4)));

        AdminAuthSnapshot snapshot = service.getSnapshot(5L);

        assertEquals(List.of("operator"), snapshot.getRoles());
        assertEquals(List.of("account:list"), snapshot.getPerms());
        ArgumentCaptor<AdminAuthSnapshot> captor = ArgumentCaptor.forClass(AdminAuthSnapshot.class);
        verify(adminAuthCache).put(eq(5L), captor.capture());
        assertEquals(List.of("operator"), captor.getValue().getRoles());
        assertEquals(List.of("account:list"), captor.getValue().getPerms());
    }

    @Test
    void shouldReturnAllEnabledPermsWhenAdminIsSuperAdmin() {
        when(adminAuthCache.get(5L)).thenReturn(null);
        when(adminRoleMapper.selectList(any())).thenReturn(List.of(link(5L, 1L)));
        when(roleMapper.selectList(any())).thenReturn(List.of(role(1L, "super_admin", 1, 1)));
        when(menuMapper.selectList(any())).thenReturn(List.of(
                menu(1L, null, 1, 1),
                menu(2L, "account:list", 1, 2),
                menu(3L, "role:list", 1, 3),
                menu(4L, "role:list", 1, 4),
                menu(5L, "disabled:perm", 0, 5)));

        AdminAuthSnapshot snapshot = service.getSnapshot(5L);

        assertEquals(List.of("super_admin"), snapshot.getRoles());
        assertEquals(List.of("account:list", "role:list"), snapshot.getPerms());
        verifyNoInteractions(roleMenuMapper);
        verify(adminAuthCache).put(eq(5L), any(AdminAuthSnapshot.class));
    }

    @Test
    void shouldReturnEmptySnapshotWhenAdminHasNoRoles() {
        when(adminAuthCache.get(5L)).thenReturn(null);
        when(adminRoleMapper.selectList(any())).thenReturn(Collections.emptyList());

        AdminAuthSnapshot snapshot = service.getSnapshot(5L);

        assertTrue(snapshot.getRoles().isEmpty());
        assertTrue(snapshot.getPerms().isEmpty());
        verifyNoInteractions(roleMapper, roleMenuMapper, menuMapper);
        verify(adminAuthCache).put(eq(5L), any(AdminAuthSnapshot.class));
    }

    @Test
    void shouldExcludeDisabledRolesWhenLoadingSnapshot() {
        when(adminAuthCache.get(5L)).thenReturn(null);
        when(adminRoleMapper.selectList(any())).thenReturn(List.of(link(5L, 10L)));
        when(roleMapper.selectList(any())).thenReturn(List.of(role(10L, "operator", 0, 1)));

        AdminAuthSnapshot snapshot = service.getSnapshot(5L);

        assertTrue(snapshot.getRoles().isEmpty());
        assertTrue(snapshot.getPerms().isEmpty());
        verifyNoInteractions(roleMenuMapper, menuMapper);
    }

    @Test
    void shouldReturnEmptyPermsWhenRoleHasNoMenus() {
        when(adminAuthCache.get(5L)).thenReturn(null);
        when(adminRoleMapper.selectList(any())).thenReturn(List.of(link(5L, 10L)));
        when(roleMapper.selectList(any())).thenReturn(List.of(role(10L, "operator", 1, 1)));
        when(roleMenuMapper.selectList(any())).thenReturn(Collections.emptyList());

        AdminAuthSnapshot snapshot = service.getSnapshot(5L);

        assertEquals(List.of("operator"), snapshot.getRoles());
        assertTrue(snapshot.getPerms().isEmpty());
        verifyNoInteractions(menuMapper);
    }

    @Test
    void shouldReturnEmptySnapshotWhenAdminIdIsNull() {
        AdminAuthSnapshot snapshot = service.getSnapshot(null);

        assertTrue(snapshot.getRoles().isEmpty());
        assertTrue(snapshot.getPerms().isEmpty());
        verifyNoInteractions(adminAuthCache, adminRoleMapper, roleMapper, roleMenuMapper, menuMapper);
    }

    @Test
    void shouldReturnRoleCodesAndPermissionCodesFromSnapshot() {
        when(adminAuthCache.get(5L)).thenReturn(
                new AdminAuthSnapshot(List.of("operator"), List.of("account:list")));

        assertEquals(List.of("operator"), service.getRoleCodes(5L));
        assertEquals(List.of("account:list"), service.getPermissionCodes(5L));
    }

    @Test
    void shouldReportSuperAdminOnlyWhenRoleCodesContainSuperAdmin() {
        when(adminAuthCache.get(1L)).thenReturn(
                new AdminAuthSnapshot(List.of("super_admin"), Collections.emptyList()));
        when(adminAuthCache.get(2L)).thenReturn(
                new AdminAuthSnapshot(List.of("operator"), Collections.emptyList()));

        assertTrue(service.isSuperAdmin(1L));
        assertFalse(service.isSuperAdmin(2L));
        assertFalse(service.isSuperAdmin(null));
    }

    @Test
    void shouldReturnEnabledRoleIdsWhenAdminHasRoles() {
        when(adminRoleMapper.selectList(any())).thenReturn(List.of(link(5L, 10L), link(5L, 11L)));
        when(roleMapper.selectList(any())).thenReturn(List.of(
                role(10L, "operator", 1, 1),
                role(11L, "disabled_role", 0, 2)));

        List<Long> roleIds = service.getEnabledRoleIds(5L);

        assertEquals(List.of(10L), roleIds);
    }

    @Test
    void shouldReturnEmptyEnabledRoleIdsWhenAdminIdIsNull() {
        assertTrue(service.getEnabledRoleIds(null).isEmpty());
        verifyNoInteractions(adminRoleMapper, roleMapper);
    }

    @Test
    void shouldEvictCachedAdminWhenEvictCacheRequested() {
        service.evictCache(5L);

        verify(adminAuthCache).evict(5L);
    }

    @Test
    void shouldIgnoreNullAdminIdWhenEvictingCache() {
        service.evictCache(null);

        verifyNoInteractions(adminAuthCache);
    }

    @Test
    void shouldEvictAllAdminsOfRoleWhenEvictCacheByRoleId() {
        when(adminRoleMapper.selectList(any())).thenReturn(
                List.of(link(5L, 10L), link(6L, 10L)));

        service.evictCacheByRoleId(10L);

        verify(adminAuthCache).evict(5L);
        verify(adminAuthCache).evict(6L);
    }

    @Test
    void shouldIgnoreNullRoleIdWhenEvictingCacheByRoleId() {
        service.evictCacheByRoleId(null);

        verifyNoInteractions(adminAuthCache, adminRoleMapper);
    }

    @Test
    void shouldEvictLinkedRoleAdminsAndSuperAdminsWhenEvictCacheByMenuId() {
        when(roleMenuMapper.selectList(any())).thenReturn(
                List.of(roleMenu(10L, 100L), roleMenu(20L, 100L)));
        when(roleMapper.selectOne(any())).thenReturn(role(1L, "super_admin", 1, 1));
        when(adminRoleMapper.selectList(any())).thenReturn(List.of(
                link(5L, 10L), link(6L, 20L), link(7L, 1L), link(5L, 1L)));

        service.evictCacheByMenuId(100L);

        verify(adminAuthCache).evict(5L);
        verify(adminAuthCache).evict(6L);
        verify(adminAuthCache).evict(7L);
    }

    @Test
    void shouldEvictLinkedRoleAdminsWhenSuperAdminRoleMissingOnMenuChange() {
        when(roleMenuMapper.selectList(any())).thenReturn(List.of(roleMenu(10L, 100L)));
        when(roleMapper.selectOne(any())).thenReturn(null);
        when(adminRoleMapper.selectList(any())).thenReturn(List.of(link(5L, 10L)));

        service.evictCacheByMenuId(100L);

        verify(adminAuthCache).evict(5L);
    }

    @Test
    void shouldEvictSuperAdminsWhenEvictSuperAdminCaches() {
        when(roleMapper.selectOne(any())).thenReturn(role(1L, "super_admin", 1, 1));
        when(adminRoleMapper.selectList(any())).thenReturn(List.of(link(7L, 1L)));

        service.evictSuperAdminCaches();

        verify(adminAuthCache).evict(7L);
    }

    @Test
    void shouldSkipEvictionWhenSuperAdminRoleMissing() {
        when(roleMapper.selectOne(any())).thenReturn(null);

        service.evictSuperAdminCaches();

        verifyNoInteractions(adminRoleMapper, adminAuthCache);
    }

    @Test
    void shouldIgnoreNullMenuIdWhenEvictingCacheByMenuId() {
        service.evictCacheByMenuId(null);

        verifyNoInteractions(adminAuthCache, roleMenuMapper, roleMapper, adminRoleMapper);
    }

    @Test
    void shouldReturnAllMenuPermsByRoleIdsIncludingDisabledMenus() {
        when(roleMenuMapper.selectList(any())).thenReturn(List.of(
                roleMenu(10L, 100L), roleMenu(10L, 101L), roleMenu(11L, 102L)));
        when(menuMapper.selectList(any())).thenReturn(List.of(
                menu(100L, "account:list", 1, 1),
                menu(101L, "account:list", 0, 2),
                menu(102L, "role:list", 1, 3)));

        List<String> perms = service.getPermissionCodesByRoleIds(List.of(10L, 11L));

        assertEquals(List.of("account:list", "role:list"), perms);
    }

    private static AdminRole link(Long adminId, Long roleId) {
        AdminRole link = new AdminRole();
        link.setAdminId(adminId);
        link.setRoleId(roleId);
        return link;
    }

    private static Role role(Long id, String roleCode, int status, int sortOrder) {
        Role role = new Role();
        role.setId(id);
        role.setRoleCode(roleCode);
        role.setStatus(status);
        role.setSortOrder(sortOrder);
        return role;
    }

    private static RoleMenu roleMenu(Long roleId, Long menuId) {
        RoleMenu link = new RoleMenu();
        link.setRoleId(roleId);
        link.setMenuId(menuId);
        return link;
    }

    private static Menu menu(Long id, String perms, int status, int sortOrder) {
        Menu menu = new Menu();
        menu.setId(id);
        menu.setPerms(perms);
        menu.setStatus(status);
        menu.setSortOrder(sortOrder);
        return menu;
    }
}
