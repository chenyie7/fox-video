package com.chenyie7.fox.service.interaction.controller;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import cn.dev33.satoken.context.mock.SaTokenContextMockUtil;
import cn.dev33.satoken.interceptor.SaInterceptor;
import com.chenyie7.fox.framework.exception.GlobalExceptionHandler;
import com.chenyie7.fox.framework.security.StpKit;
import com.chenyie7.fox.service.interaction.service.FavoriteFolderService;
import com.chenyie7.fox.service.interaction.service.FavoriteService;
import com.chenyie7.fox.service.user.security.CurrentUserProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * 未登录访问收藏接口应被登录拦截器拒绝。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
class FavoriteControllerAuthenticationTest {

    private MockMvc mockMvc;

    private FavoriteService favoriteService;

    private FavoriteFolderService folderService;

    private CurrentUserProvider currentUserProvider;

    @BeforeEach
    void setUp() {
        SaTokenContextMockUtil.setMockContext();
        favoriteService = mock(FavoriteService.class);
        folderService = mock(FavoriteFolderService.class);
        currentUserProvider = mock(CurrentUserProvider.class);
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new FavoriteFolderController(folderService, currentUserProvider),
                        new FavoriteController(favoriteService, folderService, currentUserProvider))
                .addInterceptors(new SaInterceptor(handle -> StpKit.USER.checkLogin()))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @AfterEach
    void tearDown() {
        SaTokenContextMockUtil.clearContext();
    }

    @Test
    void shouldRejectFolderListWhenNotLoggedIn() throws Exception {
        mockMvc.perform(get("/api/favorite/folder/list"))
                .andExpect(jsonPath("$.code").value("A11000"));
        verifyNoInteractions(folderService, favoriteService, currentUserProvider);
    }

    @Test
    void shouldRejectFolderCreateWhenNotLoggedIn() throws Exception {
        mockMvc.perform(post("/api/favorite/folder/create").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"新夹\"}"))
                .andExpect(jsonPath("$.code").value("A11000"));
        verifyNoInteractions(folderService, favoriteService, currentUserProvider);
    }

    @Test
    void shouldRejectFolderUpdateWhenNotLoggedIn() throws Exception {
        mockMvc.perform(post("/api/favorite/folder/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"folderId\":1}"))
                .andExpect(jsonPath("$.code").value("A11000"));
        verifyNoInteractions(folderService, favoriteService, currentUserProvider);
    }

    @Test
    void shouldRejectFolderDeleteWhenNotLoggedIn() throws Exception {
        mockMvc.perform(post("/api/favorite/folder/delete").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"folderId\":1}"))
                .andExpect(jsonPath("$.code").value("A11000"));
        verifyNoInteractions(folderService, favoriteService, currentUserProvider);
    }

    @Test
    void shouldRejectFolderSortWhenNotLoggedIn() throws Exception {
        mockMvc.perform(post("/api/favorite/folder/sort").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"folderIds\":[1]}"))
                .andExpect(jsonPath("$.code").value("A11000"));
        verifyNoInteractions(folderService, favoriteService, currentUserProvider);
    }

    @Test
    void shouldRejectPublicFolderListWhenNotLoggedIn() throws Exception {
        mockMvc.perform(get("/api/favorite/folder/public/list").param("userId", "2"))
                .andExpect(jsonPath("$.code").value("A11000"));
        verifyNoInteractions(folderService, favoriteService, currentUserProvider);
    }

    @Test
    void shouldRejectAddWhenNotLoggedIn() throws Exception {
        mockMvc.perform(post("/api/favorite/add").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"VIDEO\",\"targetId\":1}"))
                .andExpect(jsonPath("$.code").value("A11000"));
        verifyNoInteractions(folderService, favoriteService, currentUserProvider);
    }

    @Test
    void shouldRejectRemoveWhenNotLoggedIn() throws Exception {
        mockMvc.perform(post("/api/favorite/remove").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"VIDEO\",\"targetId\":1}"))
                .andExpect(jsonPath("$.code").value("A11000"));
        verifyNoInteractions(folderService, favoriteService, currentUserProvider);
    }

    @Test
    void shouldRejectStatusWhenNotLoggedIn() throws Exception {
        mockMvc.perform(get("/api/favorite/status").param("targetType", "VIDEO").param("targetId", "1"))
                .andExpect(jsonPath("$.code").value("A11000"));
        verifyNoInteractions(folderService, favoriteService, currentUserProvider);
    }

    @Test
    void shouldRejectItemListWhenNotLoggedIn() throws Exception {
        mockMvc.perform(get("/api/favorite/item/list").param("folderId", "1"))
                .andExpect(jsonPath("$.code").value("A11000"));
        verifyNoInteractions(folderService, favoriteService, currentUserProvider);
    }
}
