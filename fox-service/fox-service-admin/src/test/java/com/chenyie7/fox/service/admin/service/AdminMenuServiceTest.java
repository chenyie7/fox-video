package com.chenyie7.fox.service.admin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCodeEnum;
import com.chenyie7.fox.service.admin.dto.MenuCreateRequest;
import com.chenyie7.fox.service.admin.dto.MenuUpdateRequest;
import com.chenyie7.fox.service.admin.entity.Menu;
import com.chenyie7.fox.service.admin.entity.RoleMenu;
import com.chenyie7.fox.service.admin.exception.AdminErrorCodeEnum;
import com.chenyie7.fox.service.admin.mapper.MenuMapper;
import com.chenyie7.fox.service.admin.mapper.RoleMenuMapper;
import com.chenyie7.fox.service.admin.security.AdminAccessGuard;
import com.chenyie7.fox.service.admin.security.CurrentAdminProvider;
import com.chenyie7.fox.service.admin.vo.MenuRouteVO;
import com.chenyie7.fox.service.admin.vo.MenuTreeVO;
import com.chenyie7.fox.service.admin.vo.MenuVO;
import java.util.Collections;
import java.util.List;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * AdminMenuServiceTest。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@ExtendWith(MockitoExtension.class)
class AdminMenuServiceTest {

    @Mock
    private MenuMapper menuMapper;

    @Mock
    private RoleMenuMapper roleMenuMapper;

    @Mock
    private AdminPermissionService adminPermissionService;

    @Mock
    private CurrentAdminProvider currentAdminProvider;

    private AdminMenuService service;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, Menu.class);
        TableInfoHelper.initTableInfo(assistant, RoleMenu.class);
    }

    @BeforeEach
    void setUp() {
        AdminAccessGuard guard = new AdminAccessGuard(currentAdminProvider, adminPermissionService);
        service = new AdminMenuService(menuMapper, roleMenuMapper, adminPermissionService, guard);
    }

    @Test
    void shouldBuildMenuTreeFromFlatMenusWhenTreeRequested() {
        when(menuMapper.selectList(any())).thenReturn(List.of(
                menu(1L, 0L, "系统管理", "DIR", null, 1, 1, 1),
                menu(2L, 1L, "管理员管理", "MENU", "account:list", 1, 1, 1),
                menu(4L, 2L, "管理员详情", "BUTTON", "account:detail", 1, 1, 1),
                menu(3L, 1L, "角色管理", "MENU", "role:list", 1, 1, 2),
                menu(5L, 99L, "孤儿节点", "MENU", "orphan:list", 1, 1, 3)));

        List<MenuTreeVO> tree = service.tree();

        assertEquals(2, tree.size());
        assertEquals(1L, tree.get(0).getId());
        assertEquals(5L, tree.get(1).getId());
        assertEquals(2, tree.get(0).getChildren().size());
        assertEquals(2L, tree.get(0).getChildren().get(0).getId());
        assertEquals(1, tree.get(0).getChildren().get(0).getChildren().size());
        assertEquals(4L, tree.get(0).getChildren().get(0).getChildren().get(0).getId());
        assertEquals(3L, tree.get(0).getChildren().get(1).getId());
        assertEquals("account:detail", tree.get(0).getChildren().get(0).getChildren().get(0).getPerms());
    }

    @Test
    void shouldReturnEmptyTreeWhenNoMenusExist() {
        when(menuMapper.selectList(any())).thenReturn(null);

        assertTrue(service.tree().isEmpty());
    }

    @Test
    void shouldReturnMenuDetailWhenFound() {
        when(menuMapper.selectById(2L)).thenReturn(
                menu(2L, 1L, "管理员管理", "MENU", "account:list", 1, 1, 1));

        MenuVO vo = service.detail(2L);

        assertEquals(2L, vo.getId());
        assertEquals(1L, vo.getParentId());
        assertEquals("管理员管理", vo.getMenuName());
        assertEquals("MENU", vo.getMenuType());
        assertEquals("account:list", vo.getPerms());
    }

    @Test
    void shouldThrowNotFoundWhenMenuDetailMissing() {
        when(menuMapper.selectById(2L)).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> service.detail(2L));

        assertEquals(AdminErrorCodeEnum.MENU_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void shouldThrowNotFoundWhenMenuDetailIdIsNull() {
        BizException ex = assertThrows(BizException.class, () -> service.detail(null));

        assertEquals(AdminErrorCodeEnum.MENU_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(menuMapper);
    }

    @Test
    void shouldCreateRootDirectoryWithDefaultStatusesWhenSuperAdminCreates() {
        stubCurrentSuperAdmin();
        MenuCreateRequest request = createRequest(null, " 系统管理 ", "DIR", " /system ", "  ", " setting ",
                "   ", null, null, null);

        MenuVO vo = service.create(request);

        assertEquals(0L, vo.getParentId());
        assertEquals("系统管理", vo.getMenuName());
        assertEquals("DIR", vo.getMenuType());
        assertEquals("/system", vo.getPath());
        assertNull(vo.getComponent());
        assertEquals("setting", vo.getIcon());
        assertNull(vo.getPerms());
        assertEquals(1, vo.getVisible());
        assertEquals(1, vo.getStatus());
        assertEquals(0, vo.getSortOrder());
        ArgumentCaptor<Menu> captor = ArgumentCaptor.forClass(Menu.class);
        verify(menuMapper).insert(captor.capture());
        assertEquals("系统管理", captor.getValue().getMenuName());
        verify(adminPermissionService).evictSuperAdminCaches();
        verifyNoInteractions(roleMenuMapper);
    }

    @Test
    void shouldCreateChildMenuWithUniquePermsWhenSuperAdminCreates() {
        stubCurrentSuperAdmin();
        when(menuMapper.selectById(1L)).thenReturn(menu(1L, 0L, "系统管理", "DIR", null, 1, 1, 1));
        when(menuMapper.selectCount(any())).thenReturn(0L);
        MenuCreateRequest request = createRequest(1L, "管理员管理", "MENU", "/system/account",
                "system/account/index", "user", " account:list ", 1, 1, 2);

        MenuVO vo = service.create(request);

        assertEquals(1L, vo.getParentId());
        assertEquals("account:list", vo.getPerms());
        assertEquals("system/account/index", vo.getComponent());
        assertEquals(2, vo.getSortOrder());
        verify(menuMapper).insert(any(Menu.class));
        verify(adminPermissionService).evictSuperAdminCaches();
    }

    @Test
    void shouldThrowParentNotFoundWhenCreatingMenuWithMissingParent() {
        stubCurrentSuperAdmin();
        when(menuMapper.selectById(88L)).thenReturn(null);
        MenuCreateRequest request = createRequest(88L, "子菜单", "MENU", null, null, null, null,
                null, null, null);

        BizException ex = assertThrows(BizException.class, () -> service.create(request));

        assertEquals(AdminErrorCodeEnum.MENU_PARENT_NOT_FOUND.getCode(), ex.getCode());
        verify(menuMapper, never()).insert(any(Menu.class));
    }

    @Test
    void shouldRejectCreatingMenuUnderButtonParent() {
        stubCurrentSuperAdmin();
        when(menuMapper.selectById(2L)).thenReturn(
                menu(2L, 1L, "按钮", "BUTTON", "account:detail", 1, 1, 1));
        MenuCreateRequest request = createRequest(2L, "子菜单", "MENU", null, null, null, null,
                null, null, null);

        BizException ex = assertThrows(BizException.class, () -> service.create(request));

        assertEquals(AdminErrorCodeEnum.MENU_PARENT_INVALID.getCode(), ex.getCode());
        verify(menuMapper, never()).insert(any(Menu.class));
    }

    @Test
    void shouldThrowParentNotFoundWhenCreatingMenuWithNegativeParentId() {
        stubCurrentSuperAdmin();
        MenuCreateRequest request = createRequest(-1L, "子菜单", "MENU", null, null, null, null,
                null, null, null);

        BizException ex = assertThrows(BizException.class, () -> service.create(request));

        assertEquals(AdminErrorCodeEnum.MENU_PARENT_NOT_FOUND.getCode(), ex.getCode());
        verify(menuMapper, never()).selectById(anyLong());
    }

    @Test
    void shouldThrowPermsExistsWhenCreatingMenuWithDuplicatePerms() {
        stubCurrentSuperAdmin();
        when(menuMapper.selectCount(any())).thenReturn(1L);
        MenuCreateRequest request = createRequest(null, "按钮", "BUTTON", null, null, null,
                "account:list", null, null, null);

        BizException ex = assertThrows(BizException.class, () -> service.create(request));

        assertEquals(AdminErrorCodeEnum.MENU_PERMS_EXISTS.getCode(), ex.getCode());
        verify(menuMapper, never()).insert(any(Menu.class));
    }

    @Test
    void shouldValidateMenuTypeBeforeInsertingWhenCreatingMenu() {
        stubCurrentSuperAdmin();
        MenuCreateRequest request = createRequest(null, "菜单", "LINK", null, null, null, null,
                null, null, null);

        BizException ex = assertThrows(BizException.class, () -> service.create(request));

        assertEquals(AdminErrorCodeEnum.MENU_TYPE_INVALID.getCode(), ex.getCode());
        verify(menuMapper, never()).insert(any(Menu.class));
    }

    @Test
    void shouldRejectBlankMenuNameWhenCreatingMenu() {
        stubCurrentSuperAdmin();
        MenuCreateRequest request = createRequest(null, "  ", "DIR", null, null, null, null,
                null, null, null);

        BizException ex = assertThrows(BizException.class, () -> service.create(request));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verify(menuMapper, never()).insert(any(Menu.class));
    }

    @Test
    void shouldRejectInvalidVisibleOrStatusWhenCreatingMenu() {
        stubCurrentSuperAdmin();
        MenuCreateRequest invalidVisible = createRequest(null, "菜单", "DIR", null, null, null, null,
                2, null, null);
        MenuCreateRequest invalidStatus = createRequest(null, "菜单", "DIR", null, null, null, null,
                null, 2, null);

        BizException visibleEx = assertThrows(BizException.class, () -> service.create(invalidVisible));
        BizException statusEx = assertThrows(BizException.class, () -> service.create(invalidStatus));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), visibleEx.getCode());
        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), statusEx.getCode());
        verify(menuMapper, never()).insert(any(Menu.class));
    }

    @Test
    void shouldForbidNonSuperCreatingMenu() {
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);
        MenuCreateRequest request = createRequest(null, "菜单", "DIR", null, null, null, null,
                null, null, null);

        BizException ex = assertThrows(BizException.class, () -> service.create(request));

        assertEquals(AdminErrorCodeEnum.SUPER_ADMIN_REQUIRED.getCode(), ex.getCode());
        verify(menuMapper, never()).insert(any(Menu.class));
    }

    @Test
    void shouldUpdateAllProvidedMenuFieldsAndEvictCacheWhenSuperAdminUpdates() {
        stubCurrentSuperAdmin();
        Menu existing = menu(5L, 0L, "旧菜单", "MENU", "old:perm", 1, 1, 1);
        existing.setPath("/old");
        existing.setComponent("old/comp");
        existing.setIcon("old-icon");
        when(menuMapper.selectById(5L)).thenReturn(existing);
        when(menuMapper.selectById(1L)).thenReturn(menu(1L, 0L, "系统管理", "DIR", null, 1, 1, 1));
        when(menuMapper.selectCount(any())).thenReturn(0L);
        MenuUpdateRequest request = updateRequest(5L, 1L, " 新菜单 ", "MENU", " /new ", "   ", "  ",
                " perm:x ", 0, 0, 9);

        MenuVO vo = service.update(request);

        assertEquals(1L, vo.getParentId());
        assertEquals("新菜单", vo.getMenuName());
        assertEquals("/new", vo.getPath());
        assertNull(vo.getComponent());
        assertNull(vo.getIcon());
        assertEquals("perm:x", vo.getPerms());
        assertEquals(0, vo.getVisible());
        assertEquals(0, vo.getStatus());
        assertEquals(9, vo.getSortOrder());
        ArgumentCaptor<Menu> captor = ArgumentCaptor.forClass(Menu.class);
        verify(menuMapper).update(captor.capture(), any());
        assertEquals("新菜单", captor.getValue().getMenuName());
        verify(adminPermissionService).evictCacheByMenuId(5L);
    }

    @Test
    void shouldKeepExistingMenuFieldsWhenUpdatingOnlyId() {
        stubCurrentSuperAdmin();
        Menu existing = menu(5L, 1L, "旧菜单", "MENU", "account:list", 1, 1, 3);
        when(menuMapper.selectById(5L)).thenReturn(existing);
        MenuUpdateRequest request = new MenuUpdateRequest();
        request.setId(5L);

        MenuVO vo = service.update(request);

        assertEquals("旧菜单", vo.getMenuName());
        assertEquals("account:list", vo.getPerms());
        ArgumentCaptor<Menu> captor = ArgumentCaptor.forClass(Menu.class);
        verify(menuMapper).update(captor.capture(), any());
        assertEquals(5L, captor.getValue().getId());
        assertNull(captor.getValue().getMenuName());
        assertNull(captor.getValue().getParentId());
        verify(menuMapper, never()).selectById(1L);
        verify(adminPermissionService).evictCacheByMenuId(5L);
    }

    @Test
    void shouldClearPermsWhenUpdatingMenuWithBlankPerms() {
        stubCurrentSuperAdmin();
        Menu existing = menu(5L, 1L, "菜单", "MENU", "old:perm", 1, 1, 1);
        when(menuMapper.selectById(5L)).thenReturn(existing);
        MenuUpdateRequest request = new MenuUpdateRequest();
        request.setId(5L);
        request.setPerms("   ");

        MenuVO vo = service.update(request);

        assertNull(vo.getPerms());
        ArgumentCaptor<Menu> captor = ArgumentCaptor.forClass(Menu.class);
        verify(menuMapper).update(captor.capture(), any());
        assertNull(captor.getValue().getPerms());
        verify(menuMapper, never()).selectCount(any());
    }

    @Test
    void shouldNotValidateParentWhenParentIdUnchanged() {
        stubCurrentSuperAdmin();
        Menu existing = menu(5L, 1L, "菜单", "MENU", "account:list", 1, 1, 1);
        when(menuMapper.selectById(5L)).thenReturn(existing);
        MenuUpdateRequest request = new MenuUpdateRequest();
        request.setId(5L);
        request.setParentId(1L);

        service.update(request);

        verify(menuMapper, never()).selectById(1L);
        verify(menuMapper).update(any(Menu.class), any());
    }

    @Test
    void shouldRejectSettingMenuParentToItself() {
        stubCurrentSuperAdmin();
        Menu existing = menu(5L, 0L, "菜单", "MENU", "account:list", 1, 1, 1);
        when(menuMapper.selectById(5L)).thenReturn(existing);
        MenuUpdateRequest request = new MenuUpdateRequest();
        request.setId(5L);
        request.setParentId(5L);

        BizException ex = assertThrows(BizException.class, () -> service.update(request));

        assertEquals(AdminErrorCodeEnum.MENU_PARENT_CYCLE.getCode(), ex.getCode());
        verify(menuMapper, never()).update(any(Menu.class), any());
    }

    @Test
    void shouldRejectSettingMenuParentToDescendant() {
        stubCurrentSuperAdmin();
        Menu existing = menu(5L, 0L, "菜单", "MENU", "account:list", 1, 1, 1);
        Menu child = menu(6L, 5L, "子菜单", "MENU", "child:list", 1, 1, 1);
        when(menuMapper.selectById(5L)).thenReturn(existing);
        when(menuMapper.selectById(6L)).thenReturn(child);
        MenuUpdateRequest request = new MenuUpdateRequest();
        request.setId(5L);
        request.setParentId(6L);

        BizException ex = assertThrows(BizException.class, () -> service.update(request));

        assertEquals(AdminErrorCodeEnum.MENU_PARENT_CYCLE.getCode(), ex.getCode());
        verify(menuMapper, never()).update(any(Menu.class), any());
    }

    @Test
    void shouldRejectUpdatingMenuWithMissingParent() {
        stubCurrentSuperAdmin();
        when(menuMapper.selectById(5L)).thenReturn(menu(5L, 0L, "菜单", "MENU", "account:list", 1, 1, 1));
        when(menuMapper.selectById(88L)).thenReturn(null);
        MenuUpdateRequest request = new MenuUpdateRequest();
        request.setId(5L);
        request.setParentId(88L);

        BizException ex = assertThrows(BizException.class, () -> service.update(request));

        assertEquals(AdminErrorCodeEnum.MENU_PARENT_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectUpdatingMenuWithButtonParent() {
        stubCurrentSuperAdmin();
        when(menuMapper.selectById(5L)).thenReturn(menu(5L, 0L, "菜单", "MENU", "account:list", 1, 1, 1));
        when(menuMapper.selectById(2L)).thenReturn(menu(2L, 1L, "按钮", "BUTTON", "account:detail", 1, 1, 1));
        MenuUpdateRequest request = new MenuUpdateRequest();
        request.setId(5L);
        request.setParentId(2L);

        BizException ex = assertThrows(BizException.class, () -> service.update(request));

        assertEquals(AdminErrorCodeEnum.MENU_PARENT_INVALID.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectUpdatingMenuWithNegativeParentId() {
        stubCurrentSuperAdmin();
        when(menuMapper.selectById(5L)).thenReturn(menu(5L, 0L, "菜单", "MENU", "account:list", 1, 1, 1));
        MenuUpdateRequest request = new MenuUpdateRequest();
        request.setId(5L);
        request.setParentId(-1L);

        BizException ex = assertThrows(BizException.class, () -> service.update(request));

        assertEquals(AdminErrorCodeEnum.MENU_PARENT_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectUpdatingMenuWithDuplicatePerms() {
        stubCurrentSuperAdmin();
        when(menuMapper.selectById(5L)).thenReturn(menu(5L, 1L, "菜单", "MENU", "old:perm", 1, 1, 1));
        when(menuMapper.selectCount(any())).thenReturn(1L);
        MenuUpdateRequest request = new MenuUpdateRequest();
        request.setId(5L);
        request.setPerms("role:list");

        BizException ex = assertThrows(BizException.class, () -> service.update(request));

        assertEquals(AdminErrorCodeEnum.MENU_PERMS_EXISTS.getCode(), ex.getCode());
        verify(menuMapper, never()).update(any(Menu.class), any());
    }

    @Test
    void shouldValidateMenuUpdateFields() {
        stubCurrentSuperAdmin();
        when(menuMapper.selectById(5L)).thenReturn(menu(5L, 1L, "菜单", "MENU", "account:list", 1, 1, 1));

        MenuUpdateRequest blankName = new MenuUpdateRequest();
        blankName.setId(5L);
        blankName.setMenuName("   ");
        MenuUpdateRequest invalidType = new MenuUpdateRequest();
        invalidType.setId(5L);
        invalidType.setMenuType("LINK");
        MenuUpdateRequest invalidVisible = new MenuUpdateRequest();
        invalidVisible.setId(5L);
        invalidVisible.setVisible(2);
        MenuUpdateRequest invalidStatus = new MenuUpdateRequest();
        invalidStatus.setId(5L);
        invalidStatus.setStatus(-1);

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(),
                assertThrows(BizException.class, () -> service.update(blankName)).getCode());
        assertEquals(AdminErrorCodeEnum.MENU_TYPE_INVALID.getCode(),
                assertThrows(BizException.class, () -> service.update(invalidType)).getCode());
        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(),
                assertThrows(BizException.class, () -> service.update(invalidVisible)).getCode());
        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(),
                assertThrows(BizException.class, () -> service.update(invalidStatus)).getCode());
        verify(menuMapper, never()).update(any(Menu.class), any());
    }

    @Test
    void shouldForbidNonSuperUpdatingMenu() {
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);
        MenuUpdateRequest request = new MenuUpdateRequest();
        request.setId(5L);
        request.setMenuName("新名");

        BizException ex = assertThrows(BizException.class, () -> service.update(request));

        assertEquals(AdminErrorCodeEnum.SUPER_ADMIN_REQUIRED.getCode(), ex.getCode());
        verifyNoInteractions(menuMapper);
    }

    @Test
    void shouldThrowNotFoundWhenUpdatingMissingMenu() {
        stubCurrentSuperAdmin();
        when(menuMapper.selectById(5L)).thenReturn(null);
        MenuUpdateRequest request = new MenuUpdateRequest();
        request.setId(5L);
        request.setMenuName("新名");

        BizException ex = assertThrows(BizException.class, () -> service.update(request));

        assertEquals(AdminErrorCodeEnum.MENU_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void shouldEvictCacheBeforeRemovingLinksAndDeletingLeafMenu() {
        stubCurrentSuperAdmin();
        when(menuMapper.selectById(7L)).thenReturn(menu(7L, 2L, "按钮", "BUTTON", "account:detail", 1, 1, 1));
        when(menuMapper.selectCount(any())).thenReturn(0L);

        service.delete(7L);

        InOrder order = inOrder(adminPermissionService, roleMenuMapper, menuMapper);
        order.verify(adminPermissionService).evictCacheByMenuId(7L);
        order.verify(roleMenuMapper).delete(any());
        order.verify(menuMapper).deleteById(7L);
    }

    @Test
    void shouldRejectDeletingMenuWithChildren() {
        stubCurrentSuperAdmin();
        when(menuMapper.selectById(2L)).thenReturn(menu(2L, 1L, "管理员管理", "MENU", "account:list", 1, 1, 1));
        when(menuMapper.selectCount(any())).thenReturn(2L);

        BizException ex = assertThrows(BizException.class, () -> service.delete(2L));

        assertEquals(AdminErrorCodeEnum.MENU_HAS_CHILDREN.getCode(), ex.getCode());
        verify(adminPermissionService, never()).evictCacheByMenuId(anyLong());
        verifyNoInteractions(roleMenuMapper);
        verify(menuMapper, never()).deleteById(anyLong());
    }

    @Test
    void shouldThrowNotFoundWhenDeletingMissingMenu() {
        stubCurrentSuperAdmin();
        when(menuMapper.selectById(7L)).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> service.delete(7L));

        assertEquals(AdminErrorCodeEnum.MENU_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(roleMenuMapper);
    }

    @Test
    void shouldForbidNonSuperDeletingMenu() {
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);

        BizException ex = assertThrows(BizException.class, () -> service.delete(7L));

        assertEquals(AdminErrorCodeEnum.SUPER_ADMIN_REQUIRED.getCode(), ex.getCode());
        verifyNoInteractions(menuMapper, roleMenuMapper);
    }

    @Test
    void shouldReturnAllEnabledVisibleRoutesWhenAdminIsSuperAdmin() {
        when(menuMapper.selectList(any())).thenReturn(List.of(
                menu(1L, 0L, "系统管理", "DIR", null, 1, 1, 1),
                menu(2L, 1L, "管理员管理", "MENU", "account:list", 1, 1, 2),
                menu(3L, 1L, "禁用菜单", "MENU", "disabled:list", 0, 1, 3),
                menu(4L, 1L, "按钮", "BUTTON", "account:detail", 1, 1, 4),
                menu(5L, 1L, "隐藏菜单", "MENU", "hidden:list", 1, 0, 5)));
        when(adminPermissionService.isSuperAdmin(1L)).thenReturn(true);

        List<MenuRouteVO> routes = service.routes(1L);

        assertEquals(1, routes.size());
        assertEquals(1L, routes.get(0).getId());
        assertEquals(1, routes.get(0).getChildren().size());
        assertEquals(2L, routes.get(0).getChildren().get(0).getId());
        assertEquals("管理员管理", routes.get(0).getChildren().get(0).getMenuName());
        verifyNoInteractions(roleMenuMapper);
    }

    @Test
    void shouldFilterRoutesByEnabledRoleMenusWhenAdminIsNotSuperAdmin() {
        when(menuMapper.selectList(any())).thenReturn(List.of(
                menu(1L, 0L, "系统管理", "DIR", null, 1, 1, 1),
                menu(2L, 1L, "管理员管理", "MENU", "account:list", 1, 1, 2),
                menu(3L, 1L, "角色管理", "MENU", "role:list", 1, 1, 3)));
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);
        when(adminPermissionService.getEnabledRoleIds(9L)).thenReturn(List.of(10L));
        when(roleMenuMapper.selectList(any())).thenReturn(List.of(
                roleMenu(10L, 1L), roleMenu(10L, 2L)));

        List<MenuRouteVO> routes = service.routes(9L);

        assertEquals(1, routes.size());
        assertEquals(1L, routes.get(0).getId());
        assertEquals(1, routes.get(0).getChildren().size());
        assertEquals(2L, routes.get(0).getChildren().get(0).getId());
    }

    @Test
    void shouldPromoteAllowedChildToRootWhenParentIsNotAllowed() {
        when(menuMapper.selectList(any())).thenReturn(List.of(
                menu(1L, 0L, "系统管理", "DIR", null, 1, 1, 1),
                menu(2L, 1L, "管理员管理", "MENU", "account:list", 1, 1, 2)));
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);
        when(adminPermissionService.getEnabledRoleIds(9L)).thenReturn(List.of(10L));
        when(roleMenuMapper.selectList(any())).thenReturn(List.of(roleMenu(10L, 2L)));

        List<MenuRouteVO> routes = service.routes(9L);

        assertEquals(1, routes.size());
        assertEquals(2L, routes.get(0).getId());
        assertTrue(routes.get(0).getChildren().isEmpty());
    }

    @Test
    void shouldReturnEmptyRoutesWhenNonSuperAdminHasNoEnabledRoles() {
        when(menuMapper.selectList(any())).thenReturn(List.of(
                menu(1L, 0L, "系统管理", "DIR", null, 1, 1, 1)));
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);
        when(adminPermissionService.getEnabledRoleIds(9L)).thenReturn(Collections.emptyList());

        assertTrue(service.routes(9L).isEmpty());
        verifyNoInteractions(roleMenuMapper);
    }

    @Test
    void shouldReturnEmptyRoutesWhenNonSuperAdminRolesHaveNoMenus() {
        when(menuMapper.selectList(any())).thenReturn(List.of(
                menu(1L, 0L, "系统管理", "DIR", null, 1, 1, 1)));
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);
        when(adminPermissionService.getEnabledRoleIds(9L)).thenReturn(List.of(10L));
        when(roleMenuMapper.selectList(any())).thenReturn(Collections.emptyList());

        assertTrue(service.routes(9L).isEmpty());
    }

    @Test
    void shouldReturnEmptyRoutesWithoutCheckingRolesWhenNoVisibleMenusExist() {
        when(menuMapper.selectList(any())).thenReturn(Collections.emptyList());

        assertTrue(service.routes(1L).isEmpty());
        verifyNoInteractions(adminPermissionService, roleMenuMapper);
    }

    private void stubCurrentSuperAdmin() {
        when(currentAdminProvider.getAdminId()).thenReturn(1L);
        when(adminPermissionService.isSuperAdmin(1L)).thenReturn(true);
    }

    @Test
    void shouldRejectInvalidPermsFormatWhenCreatingMenu() {
        stubCurrentSuperAdmin();
        MenuCreateRequest request = createRequest(null, "按钮", "BUTTON", null, null, null,
                "account:list,evil", null, null, null);

        BizException ex = assertThrows(BizException.class, () -> service.create(request));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verify(menuMapper, never()).insert(any(Menu.class));
    }

    private static Menu menu(Long id, Long parentId, String name, String type, String perms,
                             int status, int visible, int sortOrder) {
        Menu menu = new Menu();
        menu.setId(id);
        menu.setParentId(parentId);
        menu.setMenuName(name);
        menu.setMenuType(type);
        menu.setPerms(perms);
        menu.setStatus(status);
        menu.setVisible(visible);
        menu.setSortOrder(sortOrder);
        return menu;
    }

    private static RoleMenu roleMenu(Long roleId, Long menuId) {
        RoleMenu link = new RoleMenu();
        link.setRoleId(roleId);
        link.setMenuId(menuId);
        return link;
    }

    private static MenuCreateRequest createRequest(Long parentId, String menuName, String menuType,
                                                   String path, String component, String icon, String perms,
                                                   Integer visible, Integer status, Integer sortOrder) {
        MenuCreateRequest request = new MenuCreateRequest();
        request.setParentId(parentId);
        request.setMenuName(menuName);
        request.setMenuType(menuType);
        request.setPath(path);
        request.setComponent(component);
        request.setIcon(icon);
        request.setPerms(perms);
        request.setVisible(visible);
        request.setStatus(status);
        request.setSortOrder(sortOrder);
        return request;
    }

    private static MenuUpdateRequest updateRequest(Long id, Long parentId, String menuName, String menuType,
                                                   String path, String component, String icon, String perms,
                                                   Integer visible, Integer status, Integer sortOrder) {
        MenuUpdateRequest request = new MenuUpdateRequest();
        request.setId(id);
        request.setParentId(parentId);
        request.setMenuName(menuName);
        request.setMenuType(menuType);
        request.setPath(path);
        request.setComponent(component);
        request.setIcon(icon);
        request.setPerms(perms);
        request.setVisible(visible);
        request.setStatus(status);
        request.setSortOrder(sortOrder);
        return request;
    }
}
