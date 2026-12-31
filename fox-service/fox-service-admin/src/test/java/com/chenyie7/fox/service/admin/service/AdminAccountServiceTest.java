package com.chenyie7.fox.service.admin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCodeEnum;
import com.chenyie7.fox.framework.config.AvatarProperties;
import com.chenyie7.fox.framework.config.AvatarUrlResolver;
import com.chenyie7.fox.service.admin.dto.AdminAccountQuery;
import com.chenyie7.fox.service.admin.dto.AdminAssignRoleRequest;
import com.chenyie7.fox.service.admin.dto.AdminCreateRequest;
import com.chenyie7.fox.service.admin.dto.AdminResetPasswordRequest;
import com.chenyie7.fox.service.admin.dto.AdminUpdateRequest;
import com.chenyie7.fox.service.admin.entity.Admin;
import com.chenyie7.fox.service.admin.entity.AdminRole;
import com.chenyie7.fox.service.admin.entity.Role;
import com.chenyie7.fox.service.admin.exception.AdminErrorCodeEnum;
import com.chenyie7.fox.service.admin.mapper.AdminMapper;
import com.chenyie7.fox.service.admin.mapper.AdminRoleMapper;
import com.chenyie7.fox.service.admin.mapper.RoleMapper;
import com.chenyie7.fox.service.admin.security.AdminAccessGuard;
import com.chenyie7.fox.service.admin.security.AdminSessionManager;
import com.chenyie7.fox.service.admin.security.CurrentAdminProvider;
import com.chenyie7.fox.service.admin.vo.AccountVO;
import com.chenyie7.fox.framework.query.PageVO;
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
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCrypt;

/**
 * AdminAccountServiceTest。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@ExtendWith(MockitoExtension.class)
class AdminAccountServiceTest {

    private static final String AVATAR_BASE_URL = "https://cdn.example.com";

    private static final String DEFAULT_AVATAR_PATH = "/static/avatar/default.png";

    @Mock
    private AdminMapper adminMapper;

    @Mock
    private RoleMapper roleMapper;

    @Mock
    private AdminRoleMapper adminRoleMapper;

    @Mock
    private AdminPermissionService adminPermissionService;

    @Mock
    private CurrentAdminProvider currentAdminProvider;

    @Mock
    private AdminSessionManager adminSessionManager;

    private AdminAccountService service;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, Admin.class);
        TableInfoHelper.initTableInfo(assistant, AdminRole.class);
        TableInfoHelper.initTableInfo(assistant, Role.class);
    }

    @BeforeEach
    void setUp() {
        AdminAccessGuard guard = new AdminAccessGuard(currentAdminProvider, adminPermissionService);
        AvatarProperties avatarProperties = new AvatarProperties();
        avatarProperties.setBaseUrl(AVATAR_BASE_URL);
        avatarProperties.setDefaultPath(DEFAULT_AVATAR_PATH);
        service = new AdminAccountService(adminMapper, roleMapper, adminRoleMapper,
                adminPermissionService, guard, adminSessionManager, avatarProperties,
                new AvatarUrlResolver(avatarProperties));
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void shouldReturnPageOfAccountsWithRolesWhenListing() {
        Admin first = admin(1L, "admin", 1);
        first.setNickname("超级管理员");
        Admin second = admin(2L, "op", 1);
        second.setNickname("运营");
        Page<Admin> pageResult = new Page<>(1, 20);
        pageResult.setRecords(List.of(first, second));
        pageResult.setTotal(2);
        when(adminMapper.selectPage(any(), any())).thenReturn(pageResult);
        when(adminRoleMapper.selectList(any())).thenReturn(List.of(link(1L, 1L), link(2L, 2L)));
        when(roleMapper.selectBatchIds(any())).thenReturn(List.of(
                role(1L, "super_admin", "超级管理员"),
                role(2L, "operator", "运营")));

        PageVO<AccountVO> result = service.list(accountQuery(1, 20, null, null));

        assertEquals(2L, result.getTotal());
        assertEquals(1L, result.getPageNum());
        assertEquals(20L, result.getPageSize());
        assertEquals(2, result.getRecords().size());
        AccountVO firstVo = result.getRecords().get(0);
        assertEquals(1L, firstVo.getId());
        assertEquals("admin", firstVo.getUsername());
        assertEquals(List.of(1L), firstVo.getRoleIds());
        assertEquals(List.of("super_admin"), firstVo.getRoleCodes());
        assertEquals(List.of("超级管理员"), firstVo.getRoleNames());
        AccountVO secondVo = result.getRecords().get(1);
        assertEquals(List.of(2L), secondVo.getRoleIds());
        assertEquals(List.of("operator"), secondVo.getRoleCodes());
        assertEquals(List.of("运营"), secondVo.getRoleNames());
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void shouldNormalizePagingArgumentsWhenListing() {
        Page<Admin> pageResult = new Page<>(1, 100);
        when(adminMapper.selectPage(any(), any())).thenReturn(pageResult);

        PageVO<AccountVO> result = service.list(accountQuery(0, 1000, "   ", null));

        assertEquals(1L, result.getPageNum());
        assertEquals(100L, result.getPageSize());
        assertTrue(result.getRecords().isEmpty());
        ArgumentCaptor<Page> captor = ArgumentCaptor.forClass(Page.class);
        verify(adminMapper).selectPage(captor.capture(), any());
        assertEquals(1L, captor.getValue().getCurrent());
        assertEquals(100L, captor.getValue().getSize());
        verifyNoInteractions(adminRoleMapper, roleMapper);
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void shouldUseDefaultPageSizeWhenListingWithNonPositivePageSize() {
        when(adminMapper.selectPage(any(), any())).thenReturn(new Page<>(1, 20));

        service.list(accountQuery(1, 0, null, null));

        ArgumentCaptor<Page> captor = ArgumentCaptor.forClass(Page.class);
        verify(adminMapper).selectPage(captor.capture(), any());
        assertEquals(20L, captor.getValue().getSize());
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void shouldReturnEmptyPageWhenMapperReturnsNull() {
        when(adminMapper.selectPage(any(), any())).thenReturn(null);

        PageVO<AccountVO> result = service.list(accountQuery(1, 20, null, 1));

        assertTrue(result.getRecords().isEmpty());
        assertEquals(0L, result.getTotal());
        verifyNoInteractions(adminRoleMapper, roleMapper);
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void shouldUseDefaultQueryWhenListingWithNullQuery() {
        Page<Admin> pageResult = new Page<>(1, 20);
        when(adminMapper.selectPage(any(), any())).thenReturn(pageResult);

        PageVO<AccountVO> result = service.list(null);

        assertEquals(1L, result.getPageNum());
        assertEquals(20L, result.getPageSize());
        assertTrue(result.getRecords().isEmpty());
    }

    @Test
    void shouldReturnAccountDetailWhenFoundAndAllowed() {
        Admin target = admin(2L, "op", 1);
        when(adminMapper.selectById(2L)).thenReturn(target);
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(true);
        when(adminRoleMapper.selectList(any())).thenReturn(List.of(link(2L, 2L)));
        when(roleMapper.selectBatchIds(any())).thenReturn(List.of(role(2L, "operator", "运营")));

        AccountVO vo = service.detail(2L);

        assertEquals(2L, vo.getId());
        assertEquals("op", vo.getUsername());
        assertEquals(List.of(2L), vo.getRoleIds());
        assertEquals(List.of("operator"), vo.getRoleCodes());
        assertEquals(List.of("运营"), vo.getRoleNames());
    }

    @Test
    void shouldThrowNotFoundWhenDetailAdminMissing() {
        when(adminMapper.selectById(2L)).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> service.detail(2L));

        assertEquals(AdminErrorCodeEnum.ADMIN_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(currentAdminProvider, adminPermissionService, adminRoleMapper, roleMapper);
    }

    @Test
    void shouldForbidNonSuperViewingSuperAdminDetail() {
        when(adminMapper.selectById(1L)).thenReturn(admin(1L, "admin", 1));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);
        when(adminPermissionService.isSuperAdmin(1L)).thenReturn(true);

        BizException ex = assertThrows(BizException.class, () -> service.detail(1L));

        assertEquals(AdminErrorCodeEnum.SUPER_ADMIN_ACCOUNT_PROTECTED.getCode(), ex.getCode());
        verifyNoInteractions(adminRoleMapper, roleMapper);
    }

    @Test
    void shouldThrowNotFoundWhenDetailIdIsNull() {
        BizException ex = assertThrows(BizException.class, () -> service.detail(null));

        assertEquals(AdminErrorCodeEnum.ADMIN_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(adminMapper);
    }

    @Test
    void shouldCreateAdminWithHashedPasswordDefaultNicknameAndRoles() {
        when(adminMapper.selectOne(any())).thenReturn(null);
        when(roleMapper.selectBatchIds(any())).thenReturn(List.of(role(2L, "operator", "运营")));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(true);
        doAnswer(invocation -> {
            Admin admin = invocation.getArgument(0);
            admin.setId(100L);
            return 1;
        }).when(adminMapper).insert(any(Admin.class));
        AdminCreateRequest request = createRequest(" bob ", "Password123", "   ", "   ", List.of(2L, 2L));

        AccountVO vo = service.create(request);

        assertEquals(100L, vo.getId());
        assertEquals("bob", vo.getUsername());
        assertEquals("bob", vo.getNickname());
        assertEquals(AVATAR_BASE_URL + DEFAULT_AVATAR_PATH, vo.getAvatarUrl());
        assertEquals(1, vo.getStatus());
        assertEquals(List.of(2L), vo.getRoleIds());
        assertEquals(List.of("operator"), vo.getRoleCodes());
        ArgumentCaptor<Admin> adminCaptor = ArgumentCaptor.forClass(Admin.class);
        verify(adminMapper).insert(adminCaptor.capture());
        Admin saved = adminCaptor.getValue();
        assertEquals("bob", saved.getUsername());
        assertNotEquals("Password123", saved.getPassword());
        assertTrue(BCrypt.checkpw("Password123", saved.getPassword()));
        assertEquals(DEFAULT_AVATAR_PATH, saved.getAvatarUrl());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<AdminRole>> linkCaptor = ArgumentCaptor.forClass(List.class);
        verify(adminRoleMapper).insert(linkCaptor.capture());
        assertEquals(1, linkCaptor.getValue().size());
        assertEquals(100L, linkCaptor.getValue().get(0).getAdminId());
        assertEquals(2L, linkCaptor.getValue().get(0).getRoleId());
        verify(adminPermissionService).isSuperAdmin(9L);
    }

    @Test
    void shouldUseProvidedNicknameAndAvatarWhenCreatingAdmin() {
        when(adminMapper.selectOne(any())).thenReturn(null);
        doAnswer(invocation -> {
            Admin admin = invocation.getArgument(0);
            admin.setId(101L);
            return 1;
        }).when(adminMapper).insert(any(Admin.class));
        AdminCreateRequest request = createRequest("bob", "Password123", " 小明 ", " /avatar/a.png ", null);

        AccountVO vo = service.create(request);

        assertEquals("小明", vo.getNickname());
        assertEquals(AVATAR_BASE_URL + "/avatar/a.png", vo.getAvatarUrl());
        assertTrue(vo.getRoleIds().isEmpty());
        verifyNoInteractions(roleMapper, adminRoleMapper);
    }

    @Test
    void shouldThrowBadRequestWhenCreatingAdminWithInvalidAvatar() {
        when(adminMapper.selectOne(any())).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> service.create(createRequest("bob", "Password123", null,
                        "https://evil.example/a.png", null)));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verify(adminMapper, never()).insert(any(Admin.class));
        verifyNoInteractions(roleMapper, adminRoleMapper);
    }

    @Test
    void shouldThrowBadRequestWhenUpdatingAdminWithInvalidAvatar() {
        Admin existing = admin(2L, "op", 1);
        when(adminMapper.selectById(2L)).thenReturn(existing);
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(true);
        AdminUpdateRequest request = new AdminUpdateRequest();
        request.setId(2L);
        request.setAvatarUrl("https://evil.example/a.png");

        BizException ex = assertThrows(BizException.class, () -> service.update(request));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verify(adminMapper, never()).updateById(any(Admin.class));
    }

    @Test
    void shouldThrowUsernameExistsWhenUsernameTaken() {
        when(adminMapper.selectOne(any())).thenReturn(admin(1L, "bob", 1));

        BizException ex = assertThrows(BizException.class,
                () -> service.create(createRequest("bob", "Password123", null, null, null)));

        assertEquals(AdminErrorCodeEnum.ADMIN_USERNAME_EXISTS.getCode(), ex.getCode());
        verify(adminMapper, never()).insert(any(Admin.class));
        verifyNoInteractions(roleMapper, adminRoleMapper);
    }

    @Test
    void shouldTranslateDuplicateKeyToUsernameExistsWhenCreatingAdmin() {
        when(adminMapper.selectOne(any())).thenReturn(null);
        doThrow(new DuplicateKeyException("dup")).when(adminMapper).insert(any(Admin.class));

        BizException ex = assertThrows(BizException.class,
                () -> service.create(createRequest("bob", "Password123", null, null, null)));

        assertEquals(AdminErrorCodeEnum.ADMIN_USERNAME_EXISTS.getCode(), ex.getCode());
        verifyNoInteractions(adminRoleMapper);
    }

    @Test
    void shouldForbidNonSuperGrantingSuperAdminRoleWhenCreatingAdmin() {
        when(adminMapper.selectOne(any())).thenReturn(null);
        when(roleMapper.selectBatchIds(any())).thenReturn(List.of(role(1L, "super_admin", "超级管理员")));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);

        BizException ex = assertThrows(BizException.class,
                () -> service.create(createRequest("bob", "Password123", null, null, List.of(1L))));

        assertEquals(AdminErrorCodeEnum.SUPER_ADMIN_ROLE_ASSIGN_FORBIDDEN.getCode(), ex.getCode());
        verify(adminMapper, never()).insert(any(Admin.class));
        verifyNoInteractions(adminRoleMapper);
    }

    @Test
    void shouldAllowSuperAdminGrantingSuperAdminRoleWhenCreatingAdmin() {
        when(adminMapper.selectOne(any())).thenReturn(null);
        when(roleMapper.selectBatchIds(any())).thenReturn(List.of(role(1L, "super_admin", "超级管理员")));
        when(currentAdminProvider.getAdminId()).thenReturn(1L);
        when(adminPermissionService.isSuperAdmin(1L)).thenReturn(true);
        doAnswer(invocation -> {
            Admin admin = invocation.getArgument(0);
            admin.setId(102L);
            return 1;
        }).when(adminMapper).insert(any(Admin.class));

        AccountVO vo = service.create(createRequest("bob", "Password123", null, null, List.of(1L)));

        assertEquals(102L, vo.getId());
        assertEquals(List.of("super_admin"), vo.getRoleCodes());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<AdminRole>> linkCaptor = ArgumentCaptor.forClass(List.class);
        verify(adminRoleMapper).insert(linkCaptor.capture());
        assertEquals(1, linkCaptor.getValue().size());
        assertEquals(1L, linkCaptor.getValue().get(0).getRoleId());
    }

    @Test
    void shouldThrowRoleNotFoundWhenCreatingAdminWithMissingRole() {
        when(adminMapper.selectOne(any())).thenReturn(null);
        when(roleMapper.selectBatchIds(any())).thenReturn(Collections.emptyList());

        BizException ex = assertThrows(BizException.class,
                () -> service.create(createRequest("bob", "Password123", null, null, List.of(77L))));

        assertEquals(AdminErrorCodeEnum.ROLE_NOT_FOUND.getCode(), ex.getCode());
        verify(adminMapper, never()).insert(any(Admin.class));
    }

    @Test
    void shouldThrowBadRequestWhenCreatingAdminWithBlankUsername() {
        BizException ex = assertThrows(BizException.class,
                () -> service.create(createRequest("  ", "Password123", null, null, null)));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verifyNoInteractions(adminMapper, roleMapper, adminRoleMapper, currentAdminProvider,
                adminPermissionService);
    }

    @Test
    void shouldThrowRoleNotFoundWhenCreatingAdminWithNullRoleId() {
        when(adminMapper.selectOne(any())).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> service.create(createRequest("bob", "Password123", null, null,
                        Arrays.asList(2L, null))));

        assertEquals(AdminErrorCodeEnum.ROLE_NOT_FOUND.getCode(), ex.getCode());
        verify(adminMapper, never()).insert(any(Admin.class));
    }

    @Test
    void shouldUpdateNicknameAndAvatarWhenUpdatingAdmin() {
        Admin existing = admin(2L, "op", 1);
        existing.setNickname("旧名");
        existing.setAvatarUrl("/avatar/old.png");
        existing.setPassword("hash");
        when(adminMapper.selectById(2L)).thenReturn(existing);
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(true);
        when(adminRoleMapper.selectList(any())).thenReturn(Collections.emptyList());
        AdminUpdateRequest request = new AdminUpdateRequest();
        request.setId(2L);
        request.setNickname(" 新名 ");
        request.setAvatarUrl(" /avatar/new.png ");

        AccountVO vo = service.update(request);

        assertEquals("新名", vo.getNickname());
        assertEquals(AVATAR_BASE_URL + "/avatar/new.png", vo.getAvatarUrl());
        ArgumentCaptor<Admin> captor = ArgumentCaptor.forClass(Admin.class);
        verify(adminMapper).updateById(captor.capture());
        assertEquals(2L, captor.getValue().getId());
        assertEquals("新名", captor.getValue().getNickname());
        assertEquals("/avatar/new.png", captor.getValue().getAvatarUrl());
        assertNull(captor.getValue().getPassword());
        assertNull(captor.getValue().getUsername());
    }

    @Test
    void shouldKeepExistingAvatarWhenUpdatingAdminWithOnlyNickname() {
        Admin existing = admin(2L, "op", 1);
        existing.setNickname("旧名");
        existing.setAvatarUrl("/avatar/old.png");
        when(adminMapper.selectById(2L)).thenReturn(existing);
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(true);
        when(adminRoleMapper.selectList(any())).thenReturn(Collections.emptyList());
        AdminUpdateRequest request = new AdminUpdateRequest();
        request.setId(2L);
        request.setNickname("新名");

        AccountVO vo = service.update(request);

        assertEquals("新名", vo.getNickname());
        assertEquals(AVATAR_BASE_URL + "/avatar/old.png", vo.getAvatarUrl());
        ArgumentCaptor<Admin> captor = ArgumentCaptor.forClass(Admin.class);
        verify(adminMapper).updateById(captor.capture());
        assertEquals("新名", captor.getValue().getNickname());
        assertNull(captor.getValue().getAvatarUrl());
    }

    @Test
    void shouldSkipUpdateWhenNoUpdatableFieldProvided() {
        Admin existing = admin(2L, "op", 1);
        existing.setNickname("旧名");
        existing.setAvatarUrl("/avatar/old.png");
        when(adminMapper.selectById(2L)).thenReturn(existing);
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(true);
        when(adminRoleMapper.selectList(any())).thenReturn(Collections.emptyList());
        AdminUpdateRequest request = new AdminUpdateRequest();
        request.setId(2L);
        request.setAvatarUrl("   ");

        AccountVO vo = service.update(request);

        assertEquals("旧名", vo.getNickname());
        assertEquals(AVATAR_BASE_URL + "/avatar/old.png", vo.getAvatarUrl());
        verify(adminMapper, never()).updateById(any(Admin.class));
    }

    @Test
    void shouldThrowBadRequestWhenUpdatingAdminWithBlankNickname() {
        Admin existing = admin(2L, "op", 1);
        when(adminMapper.selectById(2L)).thenReturn(existing);
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(true);
        AdminUpdateRequest request = new AdminUpdateRequest();
        request.setId(2L);
        request.setNickname("   ");

        BizException ex = assertThrows(BizException.class, () -> service.update(request));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verify(adminMapper, never()).updateById(any(Admin.class));
    }

    @Test
    void shouldThrowNotFoundWhenUpdatingMissingAdmin() {
        when(adminMapper.selectById(2L)).thenReturn(null);
        AdminUpdateRequest request = new AdminUpdateRequest();
        request.setId(2L);

        BizException ex = assertThrows(BizException.class, () -> service.update(request));

        assertEquals(AdminErrorCodeEnum.ADMIN_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(currentAdminProvider, adminPermissionService);
    }

    @Test
    void shouldForbidNonSuperUpdatingSuperAdmin() {
        when(adminMapper.selectById(1L)).thenReturn(admin(1L, "admin", 1));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);
        when(adminPermissionService.isSuperAdmin(1L)).thenReturn(true);
        AdminUpdateRequest request = new AdminUpdateRequest();
        request.setId(1L);
        request.setNickname("新名");

        BizException ex = assertThrows(BizException.class, () -> service.update(request));

        assertEquals(AdminErrorCodeEnum.SUPER_ADMIN_ACCOUNT_PROTECTED.getCode(), ex.getCode());
        verify(adminMapper, never()).updateById(any(Admin.class));
    }

    @Test
    void shouldEnableAdminAndEvictCacheWhenAllowed() {
        when(adminMapper.selectById(2L)).thenReturn(admin(2L, "op", 0));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(true);

        service.enable(2L);

        ArgumentCaptor<Admin> captor = ArgumentCaptor.forClass(Admin.class);
        verify(adminMapper).updateById(captor.capture());
        assertEquals(2L, captor.getValue().getId());
        assertEquals(1, captor.getValue().getStatus());
        verify(adminPermissionService).evictCache(2L);
        verify(adminSessionManager, never()).kickout(anyLong());
    }

    @Test
    void shouldForbidNonSuperEnablingSuperAdmin() {
        when(adminMapper.selectById(1L)).thenReturn(admin(1L, "admin", 0));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);
        when(adminPermissionService.isSuperAdmin(1L)).thenReturn(true);

        BizException ex = assertThrows(BizException.class, () -> service.enable(1L));

        assertEquals(AdminErrorCodeEnum.SUPER_ADMIN_ACCOUNT_PROTECTED.getCode(), ex.getCode());
        verify(adminMapper, never()).updateById(any(Admin.class));
        verify(adminPermissionService, never()).evictCache(anyLong());
    }

    @Test
    void shouldThrowNotFoundWhenEnablingMissingAdmin() {
        when(adminMapper.selectById(2L)).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> service.enable(2L));

        assertEquals(AdminErrorCodeEnum.ADMIN_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(currentAdminProvider, adminPermissionService);
    }

    @Test
    void shouldDisableAdminEvictCacheAndKickoutWhenAllowed() {
        when(adminMapper.selectById(2L)).thenReturn(admin(2L, "op", 1));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(true);
        when(adminPermissionService.isSuperAdmin(2L)).thenReturn(false);

        service.disable(2L);

        ArgumentCaptor<Admin> captor = ArgumentCaptor.forClass(Admin.class);
        verify(adminMapper).updateById(captor.capture());
        assertEquals(2L, captor.getValue().getId());
        assertEquals(0, captor.getValue().getStatus());
        verify(adminPermissionService).evictCache(2L);
        verify(adminSessionManager).kickout(2L);
    }

    @Test
    void shouldForbidDisablingSelf() {
        when(adminMapper.selectById(2L)).thenReturn(admin(2L, "op", 1));
        when(currentAdminProvider.getAdminId()).thenReturn(2L);

        BizException ex = assertThrows(BizException.class, () -> service.disable(2L));

        assertEquals(AdminErrorCodeEnum.CANNOT_DISABLE_SELF.getCode(), ex.getCode());
        verify(adminMapper, never()).updateById(any(Admin.class));
        verifyNoInteractions(adminPermissionService, adminSessionManager);
    }

    @Test
    void shouldForbidNonSuperDisablingSuperAdmin() {
        when(adminMapper.selectById(1L)).thenReturn(admin(1L, "admin", 1));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);
        when(adminPermissionService.isSuperAdmin(1L)).thenReturn(true);

        BizException ex = assertThrows(BizException.class, () -> service.disable(1L));

        assertEquals(AdminErrorCodeEnum.SUPER_ADMIN_ACCOUNT_PROTECTED.getCode(), ex.getCode());
        verify(adminMapper, never()).updateById(any(Admin.class));
        verify(adminSessionManager, never()).kickout(anyLong());
        verify(adminPermissionService, never()).evictCache(anyLong());
    }

    @Test
    void shouldForbidDisablingLastEnabledSuperAdmin() {
        when(adminMapper.selectById(1L)).thenReturn(admin(1L, "admin", 1));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(true);
        when(adminPermissionService.isSuperAdmin(1L)).thenReturn(true);
        when(roleMapper.selectOne(any())).thenReturn(role(1L, "super_admin", "超级管理员"));
        when(adminRoleMapper.selectList(any())).thenReturn(List.of(link(1L, 1L)));
        when(adminMapper.selectBatchIds(any())).thenReturn(List.of(admin(1L, "admin", 1)));

        BizException ex = assertThrows(BizException.class, () -> service.disable(1L));

        assertEquals(AdminErrorCodeEnum.CANNOT_DISABLE_LAST_SUPER_ADMIN.getCode(), ex.getCode());
        verify(adminMapper, never()).updateById(any(Admin.class));
        verify(adminSessionManager, never()).kickout(anyLong());
        verify(adminPermissionService, never()).evictCache(anyLong());
    }

    @Test
    void shouldAllowDisablingSuperAdminWhenAnotherEnabledSuperAdminExists() {
        when(adminMapper.selectById(1L)).thenReturn(admin(1L, "admin", 1));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(true);
        when(adminPermissionService.isSuperAdmin(1L)).thenReturn(true);
        when(roleMapper.selectOne(any())).thenReturn(role(1L, "super_admin", "超级管理员"));
        when(adminRoleMapper.selectList(any())).thenReturn(List.of(link(1L, 1L), link(9L, 1L)));
        when(adminMapper.selectBatchIds(any())).thenReturn(List.of(
                admin(1L, "admin", 1), admin(9L, "other", 1)));

        service.disable(1L);

        ArgumentCaptor<Admin> captor = ArgumentCaptor.forClass(Admin.class);
        verify(adminMapper).updateById(captor.capture());
        assertEquals(0, captor.getValue().getStatus());
        verify(adminPermissionService).evictCache(1L);
        verify(adminSessionManager).kickout(1L);
    }

    @Test
    void shouldNotCountDisabledSuperAdminsWhenDisablingSuperAdmin() {
        when(adminMapper.selectById(1L)).thenReturn(admin(1L, "admin", 1));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(true);
        when(adminPermissionService.isSuperAdmin(1L)).thenReturn(true);
        when(roleMapper.selectOne(any())).thenReturn(role(1L, "super_admin", "超级管理员"));
        when(adminRoleMapper.selectList(any())).thenReturn(List.of(link(1L, 1L), link(8L, 1L)));
        when(adminMapper.selectBatchIds(any())).thenReturn(List.of(
                admin(1L, "admin", 1), admin(8L, "disabled", 0)));

        BizException ex = assertThrows(BizException.class, () -> service.disable(1L));

        assertEquals(AdminErrorCodeEnum.CANNOT_DISABLE_LAST_SUPER_ADMIN.getCode(), ex.getCode());
        verify(adminMapper, never()).updateById(any(Admin.class));
    }

    @Test
    void shouldSkipLastSuperAdminCheckWhenTargetSuperAdminAlreadyDisabled() {
        when(adminMapper.selectById(1L)).thenReturn(admin(1L, "admin", 0));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(true);

        service.disable(1L);

        ArgumentCaptor<Admin> captor = ArgumentCaptor.forClass(Admin.class);
        verify(adminMapper).updateById(captor.capture());
        assertEquals(0, captor.getValue().getStatus());
        verify(adminPermissionService).evictCache(1L);
        verify(adminSessionManager).kickout(1L);
        verifyNoInteractions(roleMapper, adminRoleMapper);
        verify(adminMapper, never()).selectBatchIds(any());
    }

    @Test
    void shouldThrowNotFoundWhenDisablingMissingAdmin() {
        when(adminMapper.selectById(2L)).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> service.disable(2L));

        assertEquals(AdminErrorCodeEnum.ADMIN_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(currentAdminProvider, adminPermissionService, adminSessionManager);
    }

    @Test
    void shouldResetPasswordHashWhenAllowed() {
        when(adminMapper.selectById(2L)).thenReturn(admin(2L, "op", 1));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(true);
        AdminResetPasswordRequest request = new AdminResetPasswordRequest();
        request.setId(2L);
        request.setNewPassword("NewPass123");

        service.resetPassword(request);

        ArgumentCaptor<Admin> captor = ArgumentCaptor.forClass(Admin.class);
        verify(adminMapper).updateById(captor.capture());
        assertEquals(2L, captor.getValue().getId());
        assertNotNull(captor.getValue().getPassword());
        assertNotEquals("NewPass123", captor.getValue().getPassword());
        assertTrue(BCrypt.checkpw("NewPass123", captor.getValue().getPassword()));
        assertNull(captor.getValue().getUsername());
    }

    @Test
    void shouldForbidNonSuperResettingSuperAdminPassword() {
        when(adminMapper.selectById(1L)).thenReturn(admin(1L, "admin", 1));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);
        when(adminPermissionService.isSuperAdmin(1L)).thenReturn(true);
        AdminResetPasswordRequest request = new AdminResetPasswordRequest();
        request.setId(1L);
        request.setNewPassword("NewPass123");

        BizException ex = assertThrows(BizException.class, () -> service.resetPassword(request));

        assertEquals(AdminErrorCodeEnum.SUPER_ADMIN_ACCOUNT_PROTECTED.getCode(), ex.getCode());
        verify(adminMapper, never()).updateById(any(Admin.class));
    }

    @Test
    void shouldAssignDistinctRolesAndEvictCacheWhenSuperAdminAssigns() {
        when(adminMapper.selectById(2L)).thenReturn(admin(2L, "op", 1));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(true);
        when(adminPermissionService.isSuperAdmin(2L)).thenReturn(false);
        when(roleMapper.selectBatchIds(any())).thenReturn(List.of(role(2L, "operator", "运营")));
        AdminAssignRoleRequest request = assignRoleRequest(2L, List.of(2L, 2L));

        service.assignRole(request);

        verify(adminRoleMapper).delete(any());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<AdminRole>> captor = ArgumentCaptor.forClass(List.class);
        verify(adminRoleMapper).insert(captor.capture());
        assertEquals(1, captor.getValue().size());
        assertEquals(2L, captor.getValue().get(0).getAdminId());
        assertEquals(2L, captor.getValue().get(0).getRoleId());
        verify(adminPermissionService).evictCache(2L);
    }

    @Test
    void shouldForbidNonSuperModifyingOwnRoles() {
        when(adminMapper.selectById(9L)).thenReturn(admin(9L, "op", 1));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);

        BizException ex = assertThrows(BizException.class,
                () -> service.assignRole(assignRoleRequest(9L, List.of(2L))));

        assertEquals(AdminErrorCodeEnum.CANNOT_CHANGE_OWN_ROLES.getCode(), ex.getCode());
        verify(adminRoleMapper, never()).delete(any());
        verify(adminRoleMapper, never()).insert(anyCollection());
        verify(adminPermissionService, never()).evictCache(anyLong());
    }

    @Test
    void shouldForbidNonSuperAssigningRolesToSuperAdminAccount() {
        when(adminMapper.selectById(1L)).thenReturn(admin(1L, "admin", 1));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);
        when(adminPermissionService.isSuperAdmin(1L)).thenReturn(true);

        BizException ex = assertThrows(BizException.class,
                () -> service.assignRole(assignRoleRequest(1L, List.of(2L))));

        assertEquals(AdminErrorCodeEnum.SUPER_ADMIN_ACCOUNT_PROTECTED.getCode(), ex.getCode());
        verify(adminRoleMapper, never()).delete(any());
        verify(adminRoleMapper, never()).insert(anyCollection());
        verify(adminPermissionService, never()).evictCache(anyLong());
    }

    @Test
    void shouldForbidNonSuperAssigningSuperAdminRole() {
        when(adminMapper.selectById(2L)).thenReturn(admin(2L, "op", 1));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);
        when(adminPermissionService.isSuperAdmin(2L)).thenReturn(false);
        when(roleMapper.selectBatchIds(any())).thenReturn(List.of(role(1L, "super_admin", "超级管理员")));

        BizException ex = assertThrows(BizException.class,
                () -> service.assignRole(assignRoleRequest(2L, List.of(1L))));

        assertEquals(AdminErrorCodeEnum.SUPER_ADMIN_ROLE_ASSIGN_FORBIDDEN.getCode(), ex.getCode());
        verify(adminRoleMapper, never()).delete(any());
        verify(adminRoleMapper, never()).insert(anyCollection());
        verify(adminPermissionService, never()).evictCache(anyLong());
    }

    @Test
    void shouldForbidRemovingSuperAdminRoleFromLastEnabledSuperAdmin() {
        when(adminMapper.selectById(1L)).thenReturn(admin(1L, "admin", 1));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(true);
        when(adminPermissionService.isSuperAdmin(1L)).thenReturn(true);
        when(roleMapper.selectOne(any())).thenReturn(role(1L, "super_admin", "超级管理员"));
        when(adminRoleMapper.selectList(any())).thenReturn(List.of(link(1L, 1L)));
        when(adminMapper.selectBatchIds(any())).thenReturn(List.of(admin(1L, "admin", 1)));

        BizException ex = assertThrows(BizException.class,
                () -> service.assignRole(assignRoleRequest(1L, Collections.emptyList())));

        assertEquals(AdminErrorCodeEnum.CANNOT_REMOVE_LAST_SUPER_ADMIN.getCode(), ex.getCode());
        verify(adminRoleMapper, never()).delete(any());
        verify(adminRoleMapper, never()).insert(anyCollection());
        verify(adminPermissionService, never()).evictCache(anyLong());
    }

    @Test
    void shouldAllowRemovingSuperAdminRoleWhenAnotherEnabledSuperAdminExists() {
        when(adminMapper.selectById(1L)).thenReturn(admin(1L, "admin", 1));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(true);
        when(adminPermissionService.isSuperAdmin(1L)).thenReturn(true);
        when(roleMapper.selectBatchIds(any())).thenReturn(List.of(role(2L, "operator", "运营")));
        when(roleMapper.selectOne(any())).thenReturn(role(1L, "super_admin", "超级管理员"));
        when(adminRoleMapper.selectList(any())).thenReturn(List.of(link(1L, 1L), link(9L, 1L)));
        when(adminMapper.selectBatchIds(any())).thenReturn(List.of(
                admin(1L, "admin", 1), admin(9L, "other", 1)));

        service.assignRole(assignRoleRequest(1L, List.of(2L)));

        verify(adminRoleMapper).delete(any());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<AdminRole>> captor = ArgumentCaptor.forClass(List.class);
        verify(adminRoleMapper).insert(captor.capture());
        assertEquals(1, captor.getValue().size());
        assertEquals(1L, captor.getValue().get(0).getAdminId());
        assertEquals(2L, captor.getValue().get(0).getRoleId());
        verify(adminPermissionService).evictCache(1L);
    }

    @Test
    void shouldAllowClearingRolesWhenTargetIsNotSuperAdmin() {
        when(adminMapper.selectById(2L)).thenReturn(admin(2L, "op", 1));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(true);
        when(adminPermissionService.isSuperAdmin(2L)).thenReturn(false);

        service.assignRole(assignRoleRequest(2L, Collections.emptyList()));

        verify(adminRoleMapper).delete(any());
        verify(adminRoleMapper, never()).insert(anyCollection());
        verify(adminPermissionService).evictCache(2L);
    }

    @Test
    void shouldSkipLastSuperAdminCheckWhenTargetIsDisabledSuperAdmin() {
        when(adminMapper.selectById(1L)).thenReturn(admin(1L, "admin", 0));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(true);
        when(roleMapper.selectBatchIds(any())).thenReturn(List.of(role(2L, "operator", "运营")));

        service.assignRole(assignRoleRequest(1L, List.of(2L)));

        verify(adminRoleMapper).delete(any());
        verify(adminRoleMapper).insert(anyCollection());
        verify(adminPermissionService).evictCache(1L);
        verify(adminPermissionService, never()).isSuperAdmin(1L);
        verify(roleMapper, never()).selectOne(any());
        verify(adminRoleMapper, never()).selectList(any());
        verify(adminMapper, never()).selectBatchIds(any());
    }

    @Test
    void shouldThrowRoleNotFoundWhenAssigningMissingRole() {
        when(adminMapper.selectById(2L)).thenReturn(admin(2L, "op", 1));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(true);
        when(roleMapper.selectBatchIds(any())).thenReturn(Collections.emptyList());

        BizException ex = assertThrows(BizException.class,
                () -> service.assignRole(assignRoleRequest(2L, List.of(99L))));

        assertEquals(AdminErrorCodeEnum.ROLE_NOT_FOUND.getCode(), ex.getCode());
        verify(adminRoleMapper, never()).delete(any());
        verify(adminRoleMapper, never()).insert(anyCollection());
    }

    @Test
    void shouldThrowNotFoundWhenAssigningRolesToMissingAdmin() {
        when(adminMapper.selectById(99L)).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> service.assignRole(assignRoleRequest(99L, List.of(2L))));

        assertEquals(AdminErrorCodeEnum.ADMIN_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(currentAdminProvider, adminPermissionService, roleMapper, adminRoleMapper);
    }

    @Test
    void shouldForbidNonSuperCreatingAdminWithRoleContainingUnownedPerms() {
        when(adminMapper.selectOne(any())).thenReturn(null);
        when(roleMapper.selectBatchIds(any())).thenReturn(List.of(role(2L, "operator", "运营")));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);
        when(adminPermissionService.getPermissionCodes(9L)).thenReturn(List.of("account:list"));
        when(adminPermissionService.getPermissionCodesByRoleIds(List.of(2L)))
                .thenReturn(List.of("role:list"));

        BizException ex = assertThrows(BizException.class,
                () -> service.create(createRequest("bob", "Password123", null, null, List.of(2L))));

        assertEquals(AdminErrorCodeEnum.ROLE_UNOWNED_PERMISSION.getCode(), ex.getCode());
        verify(adminMapper, never()).insert(any(Admin.class));
        verify(adminRoleMapper, never()).insert(anyCollection());
    }

    @Test
    void shouldForbidNonSuperAssigningRoleContainingUnownedPerms() {
        when(adminMapper.selectById(2L)).thenReturn(admin(2L, "op", 1));
        when(currentAdminProvider.getAdminId()).thenReturn(9L);
        when(adminPermissionService.isSuperAdmin(9L)).thenReturn(false);
        when(adminPermissionService.isSuperAdmin(2L)).thenReturn(false);
        when(roleMapper.selectBatchIds(any())).thenReturn(List.of(role(2L, "operator", "运营")));
        when(adminPermissionService.getPermissionCodes(9L)).thenReturn(List.of("account:list"));
        when(adminPermissionService.getPermissionCodesByRoleIds(List.of(2L)))
                .thenReturn(List.of("role:list"));

        BizException ex = assertThrows(BizException.class,
                () -> service.assignRole(assignRoleRequest(2L, List.of(2L))));

        assertEquals(AdminErrorCodeEnum.ROLE_UNOWNED_PERMISSION.getCode(), ex.getCode());
        verify(adminRoleMapper, never()).delete(any());
        verify(adminRoleMapper, never()).insert(anyCollection());
    }

    @Test
    void shouldRejectTooManyRoleIdsWhenCreatingAdmin() {
        when(adminMapper.selectOne(any())).thenReturn(null);
        java.util.List<Long> roleIds = new java.util.ArrayList<>();
        for (long i = 1; i <= 201L; i++) {
            roleIds.add(i);
        }

        BizException ex = assertThrows(BizException.class,
                () -> service.create(createRequest("bob", "Password123", null, null, roleIds)));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verify(roleMapper, never()).selectBatchIds(any());
    }

    private static Admin admin(Long id, String username, int status) {
        Admin admin = new Admin();
        admin.setId(id);
        admin.setUsername(username);
        admin.setStatus(status);
        return admin;
    }

    private static Role role(Long id, String roleCode, String roleName) {
        Role role = new Role();
        role.setId(id);
        role.setRoleCode(roleCode);
        role.setRoleName(roleName);
        role.setStatus(1);
        return role;
    }

    private static AdminRole link(Long adminId, Long roleId) {
        AdminRole link = new AdminRole();
        link.setAdminId(adminId);
        link.setRoleId(roleId);
        return link;
    }

    private static AdminCreateRequest createRequest(String username, String password, String nickname,
                                                    String avatarUrl, List<Long> roleIds) {
        AdminCreateRequest request = new AdminCreateRequest();
        request.setUsername(username);
        request.setPassword(password);
        request.setNickname(nickname);
        request.setAvatarUrl(avatarUrl);
        request.setRoleIds(roleIds);
        return request;
    }

    private static AdminAssignRoleRequest assignRoleRequest(Long adminId, List<Long> roleIds) {
        AdminAssignRoleRequest request = new AdminAssignRoleRequest();
        request.setAdminId(adminId);
        request.setRoleIds(roleIds);
        return request;
    }

    private static AdminAccountQuery accountQuery(Integer pageNum, Integer pageSize,
                                                  String keyword, Integer status) {
        AdminAccountQuery query = new AdminAccountQuery();
        query.setPageNum(pageNum);
        query.setPageSize(pageSize);
        query.setKeyword(keyword);
        query.setStatus(status);
        return query;
    }
}
