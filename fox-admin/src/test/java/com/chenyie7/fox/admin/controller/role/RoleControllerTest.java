package com.chenyie7.fox.admin.controller.role;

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
import com.chenyie7.fox.service.admin.dto.RoleAssignMenuRequest;
import com.chenyie7.fox.service.admin.dto.RoleCreateRequest;
import com.chenyie7.fox.service.admin.dto.RoleUpdateRequest;
import com.chenyie7.fox.service.admin.service.AdminRoleService;
import com.chenyie7.fox.service.admin.vo.RoleDetailVO;
import com.chenyie7.fox.service.admin.vo.RoleVO;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * RoleControllerTest。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
class RoleControllerTest {

    private MockMvc mockMvc;
    private AdminRoleService adminRoleService;

    @BeforeEach
    void setUp() {
        adminRoleService = mock(AdminRoleService.class);
        mockMvc = MockMvcSupport.build(new RoleController(adminRoleService));
    }

    @Test
    void shouldReturnRoleList() throws Exception {
        RoleVO role = new RoleVO();
        role.setId(2L);
        role.setRoleCode("operator");
        when(adminRoleService.list()).thenReturn(List.of(role));

        mockMvc.perform(get("/admin/role/list"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data[0].id").isString())
                .andExpect(jsonPath("$.data[0].id").value("2"))
                .andExpect(jsonPath("$.data[0].roleCode").value("operator"));
    }

    @Test
    void shouldReturnRoleDetailWithMenuIds() throws Exception {
        RoleDetailVO detail = new RoleDetailVO();
        detail.setId(2L);
        detail.setRoleCode("operator");
        detail.setMenuIds(List.of(1L, 2L));
        when(adminRoleService.detail(2L)).thenReturn(detail);

        mockMvc.perform(get("/admin/role/detail").param("id", "2"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.id").isString())
                .andExpect(jsonPath("$.data.id").value("2"))
                .andExpect(jsonPath("$.data.menuIds[1]").isString())
                .andExpect(jsonPath("$.data.menuIds[1]").value("2"));
    }

    @Test
    void shouldReturnBadRequestWhenRoleDetailIdMissing() throws Exception {
        mockMvc.perform(get("/admin/role/detail"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminRoleService);
    }

    @Test
    void shouldCreateRoleAndReturnVo() throws Exception {
        RoleVO role = new RoleVO();
        role.setId(10L);
        role.setRoleCode("editor");
        when(adminRoleService.create(any(RoleCreateRequest.class))).thenReturn(role);

        mockMvc.perform(post("/admin/role/create").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roleCode\":\"editor\",\"roleName\":\"编辑\",\"menuIds\":[1,2]}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.roleCode").value("editor"));

        ArgumentCaptor<RoleCreateRequest> captor = ArgumentCaptor.forClass(RoleCreateRequest.class);
        verify(adminRoleService).create(captor.capture());
        assertEquals("editor", captor.getValue().getRoleCode());
        assertEquals(List.of(1L, 2L), captor.getValue().getMenuIds());
    }

    @Test
    void shouldReturnBadRequestWhenCreateRoleCodeHasInvalidFormat() throws Exception {
        mockMvc.perform(post("/admin/role/create").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roleCode\":\"super_admin,\",\"roleName\":\"编辑\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminRoleService);
    }

    @Test
    void shouldReturnBadRequestWhenCreateRoleCodeMissing() throws Exception {
        mockMvc.perform(post("/admin/role/create").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roleName\":\"编辑\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminRoleService);
    }

    @Test
    void shouldUpdateRoleAndReturnVo() throws Exception {
        RoleVO role = new RoleVO();
        role.setId(10L);
        role.setRoleName("新名");
        when(adminRoleService.update(any(RoleUpdateRequest.class))).thenReturn(role);

        mockMvc.perform(post("/admin/role/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":10,\"roleName\":\"新名\"}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.roleName").value("新名"));

        ArgumentCaptor<RoleUpdateRequest> captor = ArgumentCaptor.forClass(RoleUpdateRequest.class);
        verify(adminRoleService).update(captor.capture());
        assertEquals(10L, captor.getValue().getId());
    }

    @Test
    void shouldReturnBadRequestWhenUpdateRoleIdMissing() throws Exception {
        mockMvc.perform(post("/admin/role/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roleName\":\"新名\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminRoleService);
    }

    @Test
    void shouldDeleteRole() throws Exception {
        mockMvc.perform(post("/admin/role/delete").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":10}"))
                .andExpect(jsonPath("$.code").value("00000"));

        verify(adminRoleService).delete(10L);
    }

    @Test
    void shouldAssignMenusToRole() throws Exception {
        mockMvc.perform(post("/admin/role/assign-menu").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roleId\":10,\"menuIds\":[1,2]}"))
                .andExpect(jsonPath("$.code").value("00000"));

        ArgumentCaptor<RoleAssignMenuRequest> captor = ArgumentCaptor.forClass(RoleAssignMenuRequest.class);
        verify(adminRoleService).assignMenu(captor.capture());
        assertEquals(10L, captor.getValue().getRoleId());
        assertEquals(List.of(1L, 2L), captor.getValue().getMenuIds());
    }

    @Test
    void shouldReturnBadRequestWhenAssignMenuMenuIdsMissing() throws Exception {
        mockMvc.perform(post("/admin/role/assign-menu").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roleId\":10}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminRoleService);
    }

    @Test
    void shouldEnableRole() throws Exception {
        mockMvc.perform(post("/admin/role/enable").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":10}"))
                .andExpect(jsonPath("$.code").value("00000"));

        verify(adminRoleService).enable(10L);
    }

    @Test
    void shouldDisableRole() throws Exception {
        mockMvc.perform(post("/admin/role/disable").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":10}"))
                .andExpect(jsonPath("$.code").value("00000"));

        verify(adminRoleService).disable(10L);
    }

    @Test
    void shouldReturnBadRequestWhenDeleteRoleIdMissing() throws Exception {
        mockMvc.perform(post("/admin/role/delete").contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminRoleService);
    }
}
