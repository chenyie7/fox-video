package com.chenyie7.fox.service.admin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCodeEnum;
import com.chenyie7.fox.service.admin.dto.RoleAssignMenuRequest;
import com.chenyie7.fox.service.admin.dto.RoleCreateRequest;
import com.chenyie7.fox.service.admin.dto.RoleUpdateRequest;
import com.chenyie7.fox.service.admin.entity.AdminRole;
import com.chenyie7.fox.service.admin.entity.Menu;
import com.chenyie7.fox.service.admin.entity.Role;
import com.chenyie7.fox.service.admin.entity.RoleMenu;
import com.chenyie7.fox.service.admin.exception.AdminErrorCodeEnum;
import com.chenyie7.fox.service.admin.mapper.AdminRoleMapper;
import com.chenyie7.fox.service.admin.mapper.MenuMapper;
import com.chenyie7.fox.service.admin.mapper.RoleMapper;
import com.chenyie7.fox.service.admin.mapper.RoleMenuMapper;
import com.chenyie7.fox.service.admin.security.AdminAccessGuard;
import com.chenyie7.fox.service.admin.security.CurrentAdminProvider;
import com.chenyie7.fox.service.admin.vo.RoleDetailVO;
import com.chenyie7.fox.service.admin.vo.RoleVO;
import java.util.ArrayList;
import java.util.Arrays;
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
 * AdminRoleServiceTest。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@ExtendWith(MockitoExtension.class)
class AdminRoleServiceTest {

    @Mock
    private RoleMapper roleMapper;

    @Mock
    private MenuMapper menuMapper;

    @Mock
    private AdminRoleMapper adminRoleMapper;

    @Mock
    private RoleMenuMapper roleMenuMapper;

    @Mock
    private AdminPermissionService adminPermissionService;

    @Mock
    private CurrentAdminProvider currentAdminProvider;

    private AdminRoleService service;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, Role.class);
        TableInfoHelper.initTableInfo(assistant, Menu.class);
        TableInfoHelper.initTableInfo(assistant, AdminRole.class);
        TableInfoHelper.initTableInfo(assistant, RoleMenu.class);
    }

    @BeforeEach
    void setUp() {
        AdminAccessGuard guard = new AdminAccessGuard(currentAdminProvider, adminPermissionService);
        service = new AdminRoleService(roleMapper, menuMapper, adminRoleMapper, roleMenuMapper,
                adminPermissionService, guard);
    }

    @Test
    void shouldReturnAllRolesWhenListing() {
        Role first = role(2L, "operator", 0);
        first.setRoleName("运营");
        first.setDescription("示例");
        first.setSortOrder(2);
        first.setDataScope("ALL");
        when(roleMapper.selectList(any())).thenReturn(List.of(first));

        List<RoleVO> result = service.list();

        assertEquals(1, result.size());
        RoleVO vo = result.get(0);
        assertEquals(2L, vo.getId());
        assertEquals("operator", vo.getRoleCode());
        assertEquals("运营", vo.getRoleName());
        assertEquals("示例", vo.getDescription());
        assertEquals("ALL", vo.getDataScope());
        assertEquals(2, vo.getSortOrder());
    }

    @Test
    void shouldReturnEmptyListWhenNoRolesExist() {
        when(roleMapper.selectList(any())).thenReturn(null);

        assertTrue(service.list().isEmpty());
    }

    @Test
    void shouldReturnRoleDetailWithDistinctMenuIds() {
        Role role = role(5L, "editor", 0);
        when(roleMapper.selectById(5L)).thenReturn(role);
        when(roleMenuMapper.selectList(any())).thenReturn(List.of(
                roleMenu(5L, 3L), roleMenu(5L, 2L), roleMenu(5L, 2L)));

        RoleDetailVO vo = service.detail(5L);

        assertEquals(5L, vo.getId());
        assertEquals("editor", vo.getRoleCode());
        assertEquals(List.of(2L, 3L), vo.getMenuIds());
    }

    @Test
    void shouldThrowNotFoundWhenRoleDetailMissing() {
        when(roleMapper.selectById(5L)).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> service.detail(5L));

        assertEquals(AdminErrorCodeEnum.ROLE_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(roleMenuMapper);
    }

    @Test
    void shouldCreateRoleWithMenusAndDefaultFieldsWhenSuperAdminCreates() {
        when(roleMapper.selectOne(any())).thenReturn(null);
        when(menuMapper.selectBatchIds(any())).thenReturn(List.of(menu(1L, null), menu(2L, "account:list")));
        when(currentAdminProvider.getAdminId()).thenReturn(1L);
        when(adminPermissionService.isSuperAdmin(1L)).thenReturn(true);
        doAnswer(invocation -> {
            Role role = invocation.getArgument(0);
            role.setId(10L);
            return 1;
        }).when(roleMapper).insert(any(Role.class));
        RoleCreateRequest request = createRequest(" editor ", " 编辑 ", "  desc  ", null, null, List.of(2L, 1L, 2L));

        RoleVO vo = service.create(request);

        assertEquals(10L, vo.getId());
        assertEquals("editor", vo.getRoleCode());
        assertEquals("编辑", vo.getRoleName());
        assertEquals("desc", vo.getDescription());
        assertEquals(1, vo.getStatus());
        assertEquals(0, vo.getIsBuiltin());
        assertEquals(0, vo.getSortOrder());
        assertEquals("ALL", vo.getDataScope());
        ArgumentCaptor<Role> roleCaptor = ArgumentCaptor.forClass(Role.class);
        verify(roleMapper).insert(roleCaptor.capture());
        assertEquals("editor", roleCaptor.getValue().getRoleCode());
        verify(roleMenuMapper).delete(any());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<RoleMenu>> linkCaptor = ArgumentCaptor.forClass(List.class);
        verify(roleMenuMapper).insert(linkCaptor.capture());
        assertEquals(2, linkCaptor.getValue().size());
        assertEquals(10L, linkCaptor.getValue().get(0).getRoleId());
        assertEquals(2L, linkCaptor.getValue().get(0).getMenuId());
        assertEquals(1L, linkCaptor.getValue().get(1).getMenuId());
    }

    @Test
    void shouldCreateRoleWithCustomDataScopeAndSortOrderAndNoMenus() {
        when(roleMapper.selectOne(any())).thenReturn(null);
        doAnswer(invocation -> {
            Role role = invocation.getArgument(0);
            role.setId(11L);
            return 1;
        }).when(roleMapper).insert(any(Role.class));
        RoleCreateRequest request = createRequest("auditor", "审计", null, 7, " CUSTOM ", null);

        RoleVO vo = service.create(request);

        assertEquals(11L, vo.getId());
        assertEquals("CUSTOM", vo.getDataScope());
        assertEquals(7, vo.getSortOrder());
        verifyNoInteractions(menuMapper, roleMenuMapper, currentAdminProvider, adminPermissionService);
    }

    @Test
    void shouldThrowBadRequestWhenCreatingRoleWithBlankCodeOrName() {
        BizException blankCode = assertThrows(BizException.class,
                () -> service.create(createRequest("  ", "名称", null, null, null, null)));
        BizException blankName = assertThrows(BizException.class,
                () -> service.create(createRequest("editor", "  ", null, null, null, null)));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), blankCode.getCode());
        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), blankName.getCode());
        verifyNoInteractions(roleMapper, menuMapper, roleMenuMapper);
    }

    @Test
    void shouldRejectReservedSuperAdminRoleCodeWhenCreatingRole() {
        BizException ex = assertThrows(BizException.class,
                () -> service.create(createRequest("super_admin", "名称", null, null, null, null)));

        assertEquals(AdminErrorCodeEnum.ROLE_CODE_EXISTS.getCode(), ex.getCode());
        verifyNoInteractions(roleMapper, menuMapper, roleMenuMapper);
    }

    @Test
    void shouldThrowCodeExistsWhenCreatingRoleWithExistingCode() {
        when(roleMapper.selectOne(any())).thenReturn(role(2L, "operator", 0));

        BizException ex = assertThrows(BizException.class,
                () -> service.create(createRequest("operator", "运营", null, null, null, null)));

        assertEquals(AdminErrorCodeEnum.ROLE_CODE_EXISTS.getCode(), ex.getCode());
        verify(roleMapper, never()).insert(any(Role.class));
    }

    @Test
    void shouldThrowMenuNotFoundWhenCreatingRoleWithMissingMenu() {
        when(roleMapper.selectOne(any())).thenReturn(null);
        when(menuMapper.selectBatchIds(any())).thenReturn(Collections.emptyList());

        BizException ex = assertThrows(BizException.class,
                () -> service.create(createRequest("editor", "编辑", null, null, null, List.of(99L))));

        assertEquals(AdminErrorCodeEnum.MENU_NOT_FOUND.getCode(), ex.getCode());
        verify(roleMapper, never()).insert(any(Role.class));
    }

    @Test
    void shouldThrowMenuNotFoundWhenCreatingRoleWithNullMenuId() {
        when(roleMapper.selectOne(any())).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> service.create(createRequest("editor", "编辑", null, null, null,
                        Arrays.asList(1L, null))));

        assertEquals(AdminErrorCodeEnum.MENU_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(menuMapper, roleMenuMapper);
    }

    @Test
    void shouldForbidNonSuperGrantingUnownedPermsWhenCreatingRole() {
        when(roleMapper.selectOne(any())).thenReturn(null);
        when(menuMapper.selectBatchIds(any())).thenReturn(List.of(
                menu(2L, "account:list"), menu(3L, "role:list")));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);
        when(adminPermissionService.getPermissionCodes(9L)).thenReturn(List.of("account:list"));

        BizException ex = assertThrows(BizException.class,
                () -> service.create(createRequest("editor", "编辑", null, null, null, List.of(2L, 3L))));

        assertEquals(AdminErrorCodeEnum.PERMISSION_NOT_OWNED.getCode(), ex.getCode());
        verify(roleMapper, never()).insert(any(Role.class));
        verifyNoInteractions(roleMenuMapper);
    }

    @Test
    void shouldAllowNonSuperGrantingOwnedPermsAndPermlessMenusWhenCreatingRole() {
        when(roleMapper.selectOne(any())).thenReturn(null);
        when(menuMapper.selectBatchIds(any())).thenReturn(List.of(
                menu(1L, null), menu(2L, "account:list")));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);
        when(adminPermissionService.getPermissionCodes(9L)).thenReturn(List.of("account:list"));
        doAnswer(invocation -> {
            Role role = invocation.getArgument(0);
            role.setId(12L);
            return 1;
        }).when(roleMapper).insert(any(Role.class));

        RoleVO vo = service.create(createRequest("editor", "编辑", null, null, null, List.of(1L, 2L)));

        assertEquals(12L, vo.getId());
        verify(roleMapper).insert(any(Role.class));
        verify(roleMenuMapper).insert(anyCollection());
    }

    @Test
    void shouldUpdateRoleFieldsAndMenusWhenUpdatingRole() {
        Role existing = role(5L, "editor", 0);
        existing.setRoleName("旧名");
        existing.setDescription("旧描述");
        existing.setSortOrder(1);
        existing.setDataScope("ALL");
        when(roleMapper.selectById(5L)).thenReturn(existing);
        when(menuMapper.selectBatchIds(any())).thenReturn(List.of(menu(1L, null), menu(2L, "account:list")));
        when(currentAdminProvider.getAdminId()).thenReturn(1L);
        when(adminPermissionService.isSuperAdmin(1L)).thenReturn(true);
        RoleUpdateRequest request = updateRequest(5L, " 新名 ", "   ", 9, " SELF ", List.of(2L, 1L));

        RoleVO vo = service.update(request);

        assertEquals("新名", vo.getRoleName());
        assertNull(vo.getDescription());
        assertEquals(9, vo.getSortOrder());
        assertEquals("SELF", vo.getDataScope());
        ArgumentCaptor<Role> captor = ArgumentCaptor.forClass(Role.class);
        verify(roleMapper).update(captor.capture(), any());
        assertEquals(5L, captor.getValue().getId());
        assertEquals("新名", captor.getValue().getRoleName());
        assertNull(captor.getValue().getDescription());
        assertEquals(9, captor.getValue().getSortOrder());
        assertEquals("SELF", captor.getValue().getDataScope());
        assertNull(captor.getValue().getRoleCode());
        verify(roleMenuMapper).delete(any());
        verify(roleMenuMapper).insert(anyCollection());
        verify(adminPermissionService).evictCacheByRoleId(5L);
    }

    @Test
    void shouldKeepExistingMenusWhenUpdatingRoleWithoutMenuIds() {
        Role existing = role(5L, "editor", 0);
        existing.setRoleName("旧名");
        existing.setDescription("保留");
        existing.setSortOrder(1);
        existing.setDataScope("ALL");
        when(roleMapper.selectById(5L)).thenReturn(existing);
        RoleUpdateRequest request = updateRequest(5L, "新名", null, null, null, null);

        RoleVO vo = service.update(request);

        assertEquals("新名", vo.getRoleName());
        assertEquals("保留", vo.getDescription());
        ArgumentCaptor<Role> captor = ArgumentCaptor.forClass(Role.class);
        verify(roleMapper).update(captor.capture(), any());
        assertEquals(5L, captor.getValue().getId());
        assertEquals("新名", captor.getValue().getRoleName());
        assertNull(captor.getValue().getDescription());
        verifyNoInteractions(menuMapper, roleMenuMapper, currentAdminProvider);
        verify(adminPermissionService).evictCacheByRoleId(5L);
    }

    @Test
    void shouldRejectModifyingBuiltinRoleWhenUpdating() {
        Role builtin = role(1L, "super_admin", 1);
        when(roleMapper.selectById(1L)).thenReturn(builtin);
        RoleUpdateRequest request = updateRequest(1L, "新名", null, null, null, null);

        BizException ex = assertThrows(BizException.class, () -> service.update(request));

        assertEquals(AdminErrorCodeEnum.ROLE_BUILTIN.getCode(), ex.getCode());
        verify(roleMapper, never()).update(any(Role.class), any());
        verifyNoInteractions(roleMenuMapper, adminPermissionService);
    }

    @Test
    void shouldRejectModifyingSuperAdminRoleCodeEvenIfNotMarkedBuiltin() {
        Role role = role(1L, "super_admin", 0);
        when(roleMapper.selectById(1L)).thenReturn(role);
        RoleUpdateRequest request = updateRequest(1L, "新名", null, null, null, null);

        BizException ex = assertThrows(BizException.class, () -> service.update(request));

        assertEquals(AdminErrorCodeEnum.ROLE_BUILTIN.getCode(), ex.getCode());
    }

    @Test
    void shouldThrowNotFoundWhenUpdatingMissingRole() {
        when(roleMapper.selectById(5L)).thenReturn(null);
        RoleUpdateRequest request = updateRequest(5L, "新名", null, null, null, null);

        BizException ex = assertThrows(BizException.class, () -> service.update(request));

        assertEquals(AdminErrorCodeEnum.ROLE_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(roleMenuMapper, adminPermissionService);
    }

    @Test
    void shouldThrowBadRequestWhenUpdatingRoleWithBlankName() {
        when(roleMapper.selectById(5L)).thenReturn(role(5L, "editor", 0));
        RoleUpdateRequest request = updateRequest(5L, "   ", null, null, null, null);

        BizException ex = assertThrows(BizException.class, () -> service.update(request));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verify(roleMapper, never()).update(any(Role.class), any());
    }

    @Test
    void shouldForbidNonSuperUpdatingRoleWithUnownedMenu() {
        when(roleMapper.selectById(5L)).thenReturn(role(5L, "editor", 0));
        when(menuMapper.selectBatchIds(any())).thenReturn(List.of(menu(3L, "role:list")));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);
        when(adminPermissionService.getPermissionCodes(9L)).thenReturn(List.of("account:list"));
        RoleUpdateRequest request = updateRequest(5L, "新名", null, null, null, List.of(3L));

        BizException ex = assertThrows(BizException.class, () -> service.update(request));

        assertEquals(AdminErrorCodeEnum.PERMISSION_NOT_OWNED.getCode(), ex.getCode());
        verify(roleMapper, never()).update(any(Role.class), any());
        verifyNoInteractions(roleMenuMapper);
    }

    @Test
    void shouldRejectDeletingBuiltinRole() {
        when(roleMapper.selectById(1L)).thenReturn(role(1L, "super_admin", 1));

        BizException ex = assertThrows(BizException.class, () -> service.delete(1L));

        assertEquals(AdminErrorCodeEnum.ROLE_BUILTIN.getCode(), ex.getCode());
        verifyNoInteractions(adminRoleMapper, roleMenuMapper);
        verify(roleMapper, never()).deleteById(anyLong());
    }

    @Test
    void shouldThrowNotFoundWhenDeletingMissingRole() {
        when(roleMapper.selectById(5L)).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> service.delete(5L));

        assertEquals(AdminErrorCodeEnum.ROLE_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(adminRoleMapper, roleMenuMapper);
    }

    @Test
    void shouldRejectDeletingRoleAssignedToAdmins() {
        when(roleMapper.selectById(5L)).thenReturn(role(5L, "editor", 0));
        when(adminRoleMapper.selectCount(any())).thenReturn(1L);

        BizException ex = assertThrows(BizException.class, () -> service.delete(5L));

        assertEquals(AdminErrorCodeEnum.ROLE_IN_USE.getCode(), ex.getCode());
        verifyNoInteractions(roleMenuMapper);
        verify(roleMapper, never()).deleteById(anyLong());
        verify(adminPermissionService, never()).evictCacheByRoleId(anyLong());
    }

    @Test
    void shouldDeleteRoleMenuLinksAndEvictCacheWhenDeletingUnusedRole() {
        when(roleMapper.selectById(5L)).thenReturn(role(5L, "editor", 0));
        when(adminRoleMapper.selectCount(any())).thenReturn(0L);

        service.delete(5L);

        verify(roleMenuMapper).delete(any());
        verify(roleMapper).deleteById(5L);
        verify(adminPermissionService).evictCacheByRoleId(5L);
    }

    @Test
    void shouldAssignMenusAndEvictCacheWhenSuperAdminAssigns() {
        when(roleMapper.selectById(5L)).thenReturn(role(5L, "editor", 0));
        when(menuMapper.selectBatchIds(any())).thenReturn(List.of(menu(1L, null), menu(2L, "account:list")));
        when(currentAdminProvider.getAdminId()).thenReturn(1L);
        when(adminPermissionService.isSuperAdmin(1L)).thenReturn(true);

        service.assignMenu(assignMenuRequest(5L, List.of(2L, 1L, 2L)));

        verify(roleMenuMapper).delete(any());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<RoleMenu>> captor = ArgumentCaptor.forClass(List.class);
        verify(roleMenuMapper).insert(captor.capture());
        assertEquals(2, captor.getValue().size());
        assertEquals(2L, captor.getValue().get(0).getMenuId());
        assertEquals(1L, captor.getValue().get(1).getMenuId());
        verify(adminPermissionService).evictCacheByRoleId(5L);
    }

    @Test
    void shouldClearMenusWhenAssigningEmptyMenuList() {
        when(roleMapper.selectById(5L)).thenReturn(role(5L, "editor", 0));

        service.assignMenu(assignMenuRequest(5L, new ArrayList<>()));

        verify(roleMenuMapper).delete(any());
        verify(roleMenuMapper, never()).insert(anyCollection());
        verify(adminPermissionService).evictCacheByRoleId(5L);
        verifyNoInteractions(menuMapper, currentAdminProvider);
    }

    @Test
    void shouldThrowMenuNotFoundWhenAssigningMissingMenu() {
        when(roleMapper.selectById(5L)).thenReturn(role(5L, "editor", 0));
        when(menuMapper.selectBatchIds(any())).thenReturn(Collections.emptyList());

        BizException ex = assertThrows(BizException.class,
                () -> service.assignMenu(assignMenuRequest(5L, List.of(99L))));

        assertEquals(AdminErrorCodeEnum.MENU_NOT_FOUND.getCode(), ex.getCode());
        verify(roleMenuMapper, never()).delete(any());
        verify(adminPermissionService, never()).evictCacheByRoleId(anyLong());
    }

    @Test
    void shouldThrowMenuNotFoundWhenAssigningNullMenuId() {
        when(roleMapper.selectById(5L)).thenReturn(role(5L, "editor", 0));

        BizException ex = assertThrows(BizException.class,
                () -> service.assignMenu(assignMenuRequest(5L, Arrays.asList(1L, null))));

        assertEquals(AdminErrorCodeEnum.MENU_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(menuMapper, roleMenuMapper);
    }

    @Test
    void shouldRejectAssigningMenusToBuiltinRole() {
        when(roleMapper.selectById(1L)).thenReturn(role(1L, "super_admin", 1));

        BizException ex = assertThrows(BizException.class,
                () -> service.assignMenu(assignMenuRequest(1L, List.of(2L))));

        assertEquals(AdminErrorCodeEnum.ROLE_BUILTIN.getCode(), ex.getCode());
        verifyNoInteractions(menuMapper, roleMenuMapper, adminPermissionService);
    }

    @Test
    void shouldThrowNotFoundWhenAssigningMenusToMissingRole() {
        when(roleMapper.selectById(5L)).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> service.assignMenu(assignMenuRequest(5L, List.of(2L))));

        assertEquals(AdminErrorCodeEnum.ROLE_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void shouldAllowNonSuperAssigningOwnedMenusToRole() {
        when(roleMapper.selectById(5L)).thenReturn(role(5L, "editor", 0));
        when(menuMapper.selectBatchIds(any())).thenReturn(List.of(
                menu(1L, null), menu(2L, "account:list")));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);
        when(adminPermissionService.getPermissionCodes(9L)).thenReturn(List.of("account:list"));

        service.assignMenu(assignMenuRequest(5L, List.of(1L, 2L)));

        verify(roleMenuMapper).delete(any());
        verify(roleMenuMapper).insert(anyCollection());
        verify(adminPermissionService).evictCacheByRoleId(5L);
    }

    @Test
    void shouldForbidNonSuperAssigningUnownedMenusToRole() {
        when(roleMapper.selectById(5L)).thenReturn(role(5L, "editor", 0));
        when(menuMapper.selectBatchIds(any())).thenReturn(List.of(
                menu(2L, "account:list"), menu(3L, "role:list")));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);
        when(adminPermissionService.getPermissionCodes(9L)).thenReturn(List.of("account:list"));

        BizException ex = assertThrows(BizException.class,
                () -> service.assignMenu(assignMenuRequest(5L, List.of(2L, 3L))));

        assertEquals(AdminErrorCodeEnum.PERMISSION_NOT_OWNED.getCode(), ex.getCode());
        verify(roleMenuMapper, never()).delete(any());
        verify(roleMenuMapper, never()).insert(anyCollection());
        verify(adminPermissionService, never()).evictCacheByRoleId(anyLong());
    }

    @Test
    void shouldEnableRoleAndEvictCacheWhenAllowed() {
        Role role = role(5L, "editor", 0);
        role.setStatus(0);
        role.setDescription("保留");
        when(roleMapper.selectById(5L)).thenReturn(role);

        service.enable(5L);

        ArgumentCaptor<Role> captor = ArgumentCaptor.forClass(Role.class);
        verify(roleMapper).updateById(captor.capture());
        assertEquals(5L, captor.getValue().getId());
        assertEquals(1, captor.getValue().getStatus());
        assertNull(captor.getValue().getDescription());
        verify(adminPermissionService).evictCacheByRoleId(5L);
    }

    @Test
    void shouldDisableRoleAndEvictCacheWhenAllowed() {
        Role role = role(5L, "editor", 0);
        when(roleMapper.selectById(5L)).thenReturn(role);

        service.disable(5L);

        ArgumentCaptor<Role> captor = ArgumentCaptor.forClass(Role.class);
        verify(roleMapper).updateById(captor.capture());
        assertEquals(0, captor.getValue().getStatus());
        verify(adminPermissionService).evictCacheByRoleId(5L);
    }

    @Test
    void shouldRejectEnablingBuiltinRole() {
        when(roleMapper.selectById(1L)).thenReturn(role(1L, "super_admin", 1));

        BizException ex = assertThrows(BizException.class, () -> service.enable(1L));

        assertEquals(AdminErrorCodeEnum.ROLE_BUILTIN.getCode(), ex.getCode());
        verify(roleMapper, never()).update(any(Role.class), any());
    }

    @Test
    void shouldRejectDisablingBuiltinRole() {
        when(roleMapper.selectById(1L)).thenReturn(role(1L, "super_admin", 1));

        BizException ex = assertThrows(BizException.class, () -> service.disable(1L));

        assertEquals(AdminErrorCodeEnum.ROLE_BUILTIN.getCode(), ex.getCode());
        verify(roleMapper, never()).update(any(Role.class), any());
        verify(adminPermissionService, never()).evictCacheByRoleId(anyLong());
    }

    @Test
    void shouldRejectInvalidRoleCodeWhenCreatingRole() {
        BizException ex = assertThrows(BizException.class,
                () -> service.create(createRequest("super_admin,", "名称", null, null, null, null)));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verifyNoInteractions(roleMapper, menuMapper, roleMenuMapper);
    }

    @Test
    void shouldRejectTooManyMenuIdsWhenCreatingRole() {
        when(roleMapper.selectOne(any())).thenReturn(null);
        List<Long> menuIds = new ArrayList<>();
        for (long i = 1L; i <= 201L; i++) {
            menuIds.add(i);
        }

        BizException ex = assertThrows(BizException.class,
                () -> service.create(createRequest("editor", "编辑", null, null, null, menuIds)));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verify(menuMapper, never()).selectBatchIds(any());
    }

    private static Role role(Long id, String roleCode, int isBuiltin) {
        Role role = new Role();
        role.setId(id);
        role.setRoleCode(roleCode);
        role.setRoleName(roleCode);
        role.setStatus(1);
        role.setIsBuiltin(isBuiltin);
        return role;
    }

    private static Menu menu(Long id, String perms) {
        Menu menu = new Menu();
        menu.setId(id);
        menu.setPerms(perms);
        menu.setStatus(1);
        return menu;
    }

    private static RoleMenu roleMenu(Long roleId, Long menuId) {
        RoleMenu link = new RoleMenu();
        link.setRoleId(roleId);
        link.setMenuId(menuId);
        return link;
    }

    private static RoleCreateRequest createRequest(String roleCode, String roleName, String description,
                                                   Integer sortOrder, String dataScope, List<Long> menuIds) {
        RoleCreateRequest request = new RoleCreateRequest();
        request.setRoleCode(roleCode);
        request.setRoleName(roleName);
        request.setDescription(description);
        request.setSortOrder(sortOrder);
        request.setDataScope(dataScope);
        request.setMenuIds(menuIds);
        return request;
    }

    private static RoleUpdateRequest updateRequest(Long id, String roleName, String description,
                                                   Integer sortOrder, String dataScope, List<Long> menuIds) {
        RoleUpdateRequest request = new RoleUpdateRequest();
        request.setId(id);
        request.setRoleName(roleName);
        request.setDescription(description);
        request.setSortOrder(sortOrder);
        request.setDataScope(dataScope);
        request.setMenuIds(menuIds);
        return request;
    }

    private static RoleAssignMenuRequest assignMenuRequest(Long roleId, List<Long> menuIds) {
        RoleAssignMenuRequest request = new RoleAssignMenuRequest();
        request.setRoleId(roleId);
        request.setMenuIds(menuIds);
        return request;
    }
}
