package com.chenyie7.fox.admin.controller.menu;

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
import com.chenyie7.fox.service.admin.dto.MenuCreateRequest;
import com.chenyie7.fox.service.admin.dto.MenuUpdateRequest;
import com.chenyie7.fox.service.admin.service.AdminMenuService;
import com.chenyie7.fox.service.admin.vo.MenuTreeVO;
import com.chenyie7.fox.service.admin.vo.MenuVO;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * MenuControllerTest。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
class MenuControllerTest {

    private MockMvc mockMvc;
    private AdminMenuService adminMenuService;

    @BeforeEach
    void setUp() {
        adminMenuService = mock(AdminMenuService.class);
        mockMvc = MockMvcSupport.build(new MenuController(adminMenuService));
    }

    @Test
    void shouldReturnMenuTree() throws Exception {
        MenuTreeVO root = new MenuTreeVO();
        root.setId(1L);
        root.setMenuName("系统管理");
        root.setMenuType("DIR");
        when(adminMenuService.tree()).thenReturn(List.of(root));

        mockMvc.perform(get("/admin/menu/tree"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data[0].id").isString())
                .andExpect(jsonPath("$.data[0].id").value("1"))
                .andExpect(jsonPath("$.data[0].menuName").value("系统管理"));
    }

    @Test
    void shouldReturnMenuDetail() throws Exception {
        MenuVO menu = new MenuVO();
        menu.setId(2L);
        menu.setMenuName("管理员管理");
        menu.setPerms("account:list");
        when(adminMenuService.detail(2L)).thenReturn(menu);

        mockMvc.perform(get("/admin/menu/detail").param("id", "2"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.id").isString())
                .andExpect(jsonPath("$.data.id").value("2"))
                .andExpect(jsonPath("$.data.perms").value("account:list"));
    }

    @Test
    void shouldReturnBadRequestWhenMenuDetailIdMissing() throws Exception {
        mockMvc.perform(get("/admin/menu/detail"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminMenuService);
    }

    @Test
    void shouldReturnBadRequestWhenCreateMenuPermsFormatInvalid() throws Exception {
        mockMvc.perform(post("/admin/menu/create").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menuName\":\"新菜单\",\"menuType\":\"MENU\","
                                + "\"perms\":\"account:list,evil\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminMenuService);
    }

    @Test
    void shouldCreateMenuAndReturnVo() throws Exception {
        MenuVO menu = new MenuVO();
        menu.setId(20L);
        menu.setMenuName("新菜单");
        menu.setMenuType("MENU");
        when(adminMenuService.create(any(MenuCreateRequest.class))).thenReturn(menu);

        mockMvc.perform(post("/admin/menu/create").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parentId\":1,\"menuName\":\"新菜单\",\"menuType\":\"MENU\","
                                + "\"perms\":\"new:list\"}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.menuName").value("新菜单"));

        ArgumentCaptor<MenuCreateRequest> captor = ArgumentCaptor.forClass(MenuCreateRequest.class);
        verify(adminMenuService).create(captor.capture());
        assertEquals(1L, captor.getValue().getParentId());
        assertEquals("new:list", captor.getValue().getPerms());
    }

    @Test
    void shouldReturnBadRequestWhenCreateMenuTypeInvalid() throws Exception {
        mockMvc.perform(post("/admin/menu/create").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menuName\":\"新菜单\",\"menuType\":\"LINK\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminMenuService);
    }

    @Test
    void shouldUpdateMenuAndReturnVo() throws Exception {
        MenuVO menu = new MenuVO();
        menu.setId(20L);
        menu.setMenuName("改名");
        when(adminMenuService.update(any(MenuUpdateRequest.class))).thenReturn(menu);

        mockMvc.perform(post("/admin/menu/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":20,\"menuName\":\"改名\"}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.menuName").value("改名"));

        ArgumentCaptor<MenuUpdateRequest> captor = ArgumentCaptor.forClass(MenuUpdateRequest.class);
        verify(adminMenuService).update(captor.capture());
        assertEquals(20L, captor.getValue().getId());
    }

    @Test
    void shouldReturnBadRequestWhenUpdateMenuTypeInvalid() throws Exception {
        mockMvc.perform(post("/admin/menu/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":20,\"menuType\":\"LINK\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminMenuService);
    }

    @Test
    void shouldDeleteMenu() throws Exception {
        mockMvc.perform(post("/admin/menu/delete").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":20}"))
                .andExpect(jsonPath("$.code").value("00000"));

        verify(adminMenuService).delete(20L);
    }

    @Test
    void shouldReturnBadRequestWhenDeleteMenuIdMissing() throws Exception {
        mockMvc.perform(post("/admin/menu/delete").contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminMenuService);
    }
}
