package com.chenyie7.fox.admin.controller.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.chenyie7.fox.admin.support.MockMvcSupport;
import com.chenyie7.fox.service.admin.dto.AdminAccountQuery;
import com.chenyie7.fox.service.admin.dto.AdminAssignRoleRequest;
import com.chenyie7.fox.service.admin.dto.AdminCreateRequest;
import com.chenyie7.fox.service.admin.dto.AdminResetPasswordRequest;
import com.chenyie7.fox.service.admin.dto.AdminUpdateRequest;
import com.chenyie7.fox.service.admin.service.AdminAccountService;
import com.chenyie7.fox.service.admin.vo.AccountVO;
import com.chenyie7.fox.framework.query.PageVO;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * AccountControllerTest。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
class AccountControllerTest {

    private MockMvc mockMvc;
    private AdminAccountService adminAccountService;

    @BeforeEach
    void setUp() {
        adminAccountService = mock(AdminAccountService.class);
        mockMvc = MockMvcSupport.build(new AccountController(adminAccountService));
    }

    @Test
    void shouldReturnPageWhenListingAccounts() throws Exception {
        AccountVO vo = new AccountVO();
        vo.setId(1L);
        vo.setUsername("admin");
        vo.setRoleIds(List.of(2L));
        when(adminAccountService.list(any(AdminAccountQuery.class)))
                .thenReturn(PageVO.of(List.of(vo), 1L, 1L, 20L));

        mockMvc.perform(post("/admin/account/list").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pageNum\":1,\"pageSize\":20,\"keyword\":\"bob\",\"status\":1}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].id").isString())
                .andExpect(jsonPath("$.data.records[0].id").value("1"))
                .andExpect(jsonPath("$.data.records[0].roleIds[0]").isString())
                .andExpect(jsonPath("$.data.records[0].roleIds[0]").value("2"))
                .andExpect(jsonPath("$.data.records[0].username").value("admin"));

        ArgumentCaptor<AdminAccountQuery> captor = ArgumentCaptor.forClass(AdminAccountQuery.class);
        verify(adminAccountService).list(captor.capture());
        assertEquals(1, captor.getValue().getPageNum());
        assertEquals(20, captor.getValue().getPageSize());
        assertEquals("bob", captor.getValue().getKeyword());
        assertEquals(1, captor.getValue().getStatus());
    }

    @Test
    void shouldUseDefaultPagingWhenListingAccountsWithoutBodyFields() throws Exception {
        when(adminAccountService.list(any(AdminAccountQuery.class)))
                .thenReturn(PageVO.of(List.of(), 0L, 1L, 20L));

        mockMvc.perform(post("/admin/account/list").contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(jsonPath("$.code").value("00000"));

        ArgumentCaptor<AdminAccountQuery> captor = ArgumentCaptor.forClass(AdminAccountQuery.class);
        verify(adminAccountService).list(captor.capture());
        assertEquals(1, captor.getValue().getPageNum());
        assertEquals(20, captor.getValue().getPageSize());
        assertEquals(null, captor.getValue().getKeyword());
        assertEquals(null, captor.getValue().getStatus());
    }

    @Test
    void shouldReturnBadRequestWhenListingAccountsWithPageSizeOverLimit() throws Exception {
        mockMvc.perform(post("/admin/account/list").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pageSize\":101}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminAccountService);
    }

    @Test
    void shouldReturnAccountDetailWhenRequested() throws Exception {
        AccountVO vo = new AccountVO();
        vo.setId(2L);
        vo.setUsername("op");
        when(adminAccountService.detail(2L)).thenReturn(vo);

        mockMvc.perform(get("/admin/account/detail").param("id", "2"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.id").isString())
                .andExpect(jsonPath("$.data.id").value("2"))
                .andExpect(jsonPath("$.data.username").value("op"));
    }

    @Test
    void shouldReturnBadRequestWhenAccountDetailIdMissing() throws Exception {
        mockMvc.perform(get("/admin/account/detail"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminAccountService);
    }

    @Test
    void shouldCreateAccountAndReturnVo() throws Exception {
        AccountVO vo = new AccountVO();
        vo.setId(10L);
        vo.setUsername("bob");
        when(adminAccountService.create(any(AdminCreateRequest.class))).thenReturn(vo);

        mockMvc.perform(post("/admin/account/create").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"bob\",\"password\":\"Password123\",\"nickname\":\"小明\","
                                + "\"roleIds\":[2]}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.username").value("bob"));

        ArgumentCaptor<AdminCreateRequest> captor = ArgumentCaptor.forClass(AdminCreateRequest.class);
        verify(adminAccountService).create(captor.capture());
        assertEquals("bob", captor.getValue().getUsername());
        assertEquals("Password123", captor.getValue().getPassword());
        assertEquals(List.of(2L), captor.getValue().getRoleIds());
    }

    @Test
    void shouldAllowEmptyAvatarWhenCreatingAccount() throws Exception {
        AccountVO vo = new AccountVO();
        vo.setId(11L);
        vo.setUsername("bob");
        when(adminAccountService.create(any(AdminCreateRequest.class))).thenReturn(vo);

        mockMvc.perform(post("/admin/account/create").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"bob\",\"password\":\"Password123\",\"avatarUrl\":\"\"}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.username").value("bob"));

        ArgumentCaptor<AdminCreateRequest> captor = ArgumentCaptor.forClass(AdminCreateRequest.class);
        verify(adminAccountService).create(captor.capture());
        assertEquals("", captor.getValue().getAvatarUrl());
    }

    @Test
    void shouldReturnBadRequestWhenCreateAvatarViolatesPathWhitelist() throws Exception {
        mockMvc.perform(post("/admin/account/create").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"bob\",\"password\":\"Password123\","
                                + "\"avatarUrl\":\"https://evil.example/a.png\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminAccountService);
    }

    @Test
    void shouldReturnBadRequestWhenCreatePasswordTooShort() throws Exception {
        mockMvc.perform(post("/admin/account/create").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"bob\",\"password\":\"123\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminAccountService);
    }

    @Test
    void shouldUpdateAccountAndReturnVo() throws Exception {
        AccountVO vo = new AccountVO();
        vo.setId(2L);
        vo.setNickname("新名");
        when(adminAccountService.update(any(AdminUpdateRequest.class))).thenReturn(vo);

        mockMvc.perform(post("/admin/account/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":2,\"nickname\":\"新名\"}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.nickname").value("新名"));

        ArgumentCaptor<AdminUpdateRequest> captor = ArgumentCaptor.forClass(AdminUpdateRequest.class);
        verify(adminAccountService).update(captor.capture());
        assertEquals(2L, captor.getValue().getId());
        assertEquals("新名", captor.getValue().getNickname());
    }

    @Test
    void shouldReturnBadRequestWhenUpdateIdMissing() throws Exception {
        mockMvc.perform(post("/admin/account/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"新名\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminAccountService);
    }

    @Test
    void shouldAllowBlankAvatarWhenUpdatingAccount() throws Exception {
        AccountVO vo = new AccountVO();
        vo.setId(2L);
        vo.setNickname("新名");
        when(adminAccountService.update(any(AdminUpdateRequest.class))).thenReturn(vo);

        mockMvc.perform(post("/admin/account/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":2,\"avatarUrl\":\"   \"}"))
                .andExpect(jsonPath("$.code").value("00000"));

        ArgumentCaptor<AdminUpdateRequest> captor = ArgumentCaptor.forClass(AdminUpdateRequest.class);
        verify(adminAccountService).update(captor.capture());
        assertEquals("   ", captor.getValue().getAvatarUrl());
    }

    @Test
    void shouldReturnBadRequestWhenUpdateAvatarViolatesPathWhitelist() throws Exception {
        mockMvc.perform(post("/admin/account/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":2,\"avatarUrl\":\"https://evil.example/a.png\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminAccountService);
    }

    @Test
    void shouldEnableAccount() throws Exception {
        mockMvc.perform(post("/admin/account/enable").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":5}"))
                .andExpect(jsonPath("$.code").value("00000"));

        verify(adminAccountService).enable(5L);
    }

    @Test
    void shouldDisableAccount() throws Exception {
        mockMvc.perform(post("/admin/account/disable").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":5}"))
                .andExpect(jsonPath("$.code").value("00000"));

        verify(adminAccountService).disable(5L);
    }

    @Test
    void shouldReturnBadRequestWhenEnableIdMissing() throws Exception {
        mockMvc.perform(post("/admin/account/enable").contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminAccountService);
    }

    @Test
    void shouldResetPassword() throws Exception {
        mockMvc.perform(post("/admin/account/reset-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":5,\"newPassword\":\"NewPass123\"}"))
                .andExpect(jsonPath("$.code").value("00000"));

        ArgumentCaptor<AdminResetPasswordRequest> captor =
                ArgumentCaptor.forClass(AdminResetPasswordRequest.class);
        verify(adminAccountService).resetPassword(captor.capture());
        assertEquals(5L, captor.getValue().getId());
        assertEquals("NewPass123", captor.getValue().getNewPassword());
    }

    @Test
    void shouldReturnBadRequestWhenResetPasswordTooShort() throws Exception {
        mockMvc.perform(post("/admin/account/reset-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":5,\"newPassword\":\"123\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminAccountService);
    }

    @Test
    void shouldAssignRoles() throws Exception {
        mockMvc.perform(post("/admin/account/assign-role").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"adminId\":5,\"roleIds\":[1,2]}"))
                .andExpect(jsonPath("$.code").value("00000"));

        ArgumentCaptor<AdminAssignRoleRequest> captor =
                ArgumentCaptor.forClass(AdminAssignRoleRequest.class);
        verify(adminAccountService).assignRole(captor.capture());
        assertEquals(5L, captor.getValue().getAdminId());
        assertEquals(List.of(1L, 2L), captor.getValue().getRoleIds());
    }

    @Test
    void shouldReturnBadRequestWhenAssignRoleMissingRoleIds() throws Exception {
        mockMvc.perform(post("/admin/account/assign-role").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"adminId\":5}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminAccountService);
    }
}
