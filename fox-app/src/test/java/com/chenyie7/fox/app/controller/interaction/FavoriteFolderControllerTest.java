package com.chenyie7.fox.app.controller.interaction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.chenyie7.fox.app.support.MockMvcSupport;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.service.interaction.dto.FolderCreateRequest;
import com.chenyie7.fox.service.interaction.dto.FolderSortRequest;
import com.chenyie7.fox.service.interaction.dto.FolderUpdateRequest;
import com.chenyie7.fox.service.interaction.enums.FavoriteVisibility;
import com.chenyie7.fox.service.interaction.exception.FavoriteErrorCode;
import com.chenyie7.fox.service.interaction.service.FavoriteFolderService;
import com.chenyie7.fox.service.interaction.vo.FavoriteFolderVO;
import com.chenyie7.fox.service.user.security.CurrentUserProvider;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * FavoriteFolderControllerTest。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
class FavoriteFolderControllerTest {

    private static final Long USER_ID = 1L;

    private static final long FOLDER_ID = 927309179838791681L;

    private MockMvc mockMvc;

    private FavoriteFolderService folderService;

    private CurrentUserProvider currentUserProvider;

    @BeforeEach
    void setUp() {
        folderService = mock(FavoriteFolderService.class);
        currentUserProvider = mock(CurrentUserProvider.class);
        mockMvc = MockMvcSupport.build(
                new FavoriteFolderController(folderService, currentUserProvider));
    }

    @Test
    void shouldListFoldersWithTargetParamsAndSerializeFolderIdAsString() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(folderService.listFolders(USER_ID, "VIDEO", 100L)).thenReturn(Collections.singletonList(
                folderVO(FOLDER_ID, "默认收藏夹", FavoriteVisibility.PRIVATE, true, 0, 2L, true)));

        mockMvc.perform(get("/api/favorite/folder/list").param("targetType", "VIDEO").param("targetId", "100"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data[0].folderId").value(String.valueOf(FOLDER_ID)))
                .andExpect(jsonPath("$.data[0].name").value("默认收藏夹"))
                .andExpect(jsonPath("$.data[0].visibility").value("PRIVATE"))
                .andExpect(jsonPath("$.data[0].isDefault").value(true))
                .andExpect(jsonPath("$.data[0].sortOrder").value(0))
                .andExpect(jsonPath("$.data[0].itemCount").value(2))
                .andExpect(jsonPath("$.data[0].containsTarget").value(true));
    }

    @Test
    void shouldListFoldersWithoutContainsTargetWhenNoTargetParams() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(folderService.listFolders(USER_ID, null, null)).thenReturn(Collections.singletonList(
                folderVO(FOLDER_ID, "默认收藏夹", FavoriteVisibility.PRIVATE, true, 0, 0L, null)));

        mockMvc.perform(get("/api/favorite/folder/list"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data[0].containsTarget").doesNotExist());
    }

    @Test
    void shouldReturnServiceErrorWhenListTargetTypeUnsupported() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(folderService.listFolders(USER_ID, "AUDIO", 100L))
                .thenThrow(new BizException(FavoriteErrorCode.TARGET_TYPE_UNSUPPORTED));

        mockMvc.perform(get("/api/favorite/folder/list").param("targetType", "AUDIO").param("targetId", "100"))
                .andExpect(jsonPath("$.code").value("A14006"))
                .andExpect(jsonPath("$.message").value("不支持的收藏目标类型"));
    }

    @Test
    void shouldCreateFolderAndPassRequestFields() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(folderService.createFolder(eq(USER_ID), any(FolderCreateRequest.class)))
                .thenReturn(folderVO(FOLDER_ID, "新夹", FavoriteVisibility.PRIVATE, false, 1, 0L, null));

        mockMvc.perform(post("/api/favorite/folder/create").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"新夹\",\"description\":\"简介\"}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.folderId").value(String.valueOf(FOLDER_ID)))
                .andExpect(jsonPath("$.data.name").value("新夹"))
                .andExpect(jsonPath("$.data.visibility").value("PRIVATE"));

        ArgumentCaptor<FolderCreateRequest> captor = ArgumentCaptor.forClass(FolderCreateRequest.class);
        verify(folderService).createFolder(eq(USER_ID), captor.capture());
        assertEquals("新夹", captor.getValue().getName());
        assertEquals("简介", captor.getValue().getDescription());
        assertNull(captor.getValue().getVisibility());
    }

    @Test
    void shouldReturnBadRequestWhenCreateNameBlank() throws Exception {
        mockMvc.perform(post("/api/favorite/folder/create").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(folderService, currentUserProvider);
    }

    @Test
    void shouldReturnBadRequestWhenCreateNameTooLong() throws Exception {
        mockMvc.perform(post("/api/favorite/folder/create").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + "a".repeat(31) + "\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(folderService, currentUserProvider);
    }

    @Test
    void shouldReturnBadRequestWhenCreateDescriptionTooLong() throws Exception {
        mockMvc.perform(post("/api/favorite/folder/create").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"新夹\",\"description\":\"" + "a".repeat(201) + "\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(folderService, currentUserProvider);
    }

    @Test
    void shouldReturnBadRequestWhenCreateVisibilityInvalid() throws Exception {
        mockMvc.perform(post("/api/favorite/folder/create").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"新夹\",\"visibility\":\"FRIENDS\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(folderService, currentUserProvider);
    }

    @Test
    void shouldUpdateFolderAndAcceptStringFolderId() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(folderService.updateFolder(eq(USER_ID), any(FolderUpdateRequest.class)))
                .thenReturn(folderVO(FOLDER_ID, "新名", FavoriteVisibility.PUBLIC, false, 1, 0L, null));

        mockMvc.perform(post("/api/favorite/folder/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"folderId\":\"" + FOLDER_ID
                                + "\",\"name\":\"新名\",\"visibility\":\"PUBLIC\"}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.name").value("新名"))
                .andExpect(jsonPath("$.data.visibility").value("PUBLIC"));

        ArgumentCaptor<FolderUpdateRequest> captor = ArgumentCaptor.forClass(FolderUpdateRequest.class);
        verify(folderService).updateFolder(eq(USER_ID), captor.capture());
        assertEquals(FOLDER_ID, captor.getValue().getFolderId());
        assertEquals("新名", captor.getValue().getName());
        assertEquals(FavoriteVisibility.PUBLIC, captor.getValue().getVisibility());
    }

    @Test
    void shouldReturnBadRequestWhenUpdateFolderIdMissing() throws Exception {
        mockMvc.perform(post("/api/favorite/folder/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"新名\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(folderService, currentUserProvider);
    }

    @Test
    void shouldReturnFolderNotFoundWhenUpdateRejectedByService() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(folderService.updateFolder(eq(USER_ID), any(FolderUpdateRequest.class)))
                .thenThrow(new BizException(FavoriteErrorCode.FOLDER_NOT_FOUND));

        mockMvc.perform(post("/api/favorite/folder/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"folderId\":100}"))
                .andExpect(jsonPath("$.code").value("A14001"));
    }

    @Test
    void shouldDeleteFolder() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);

        mockMvc.perform(post("/api/favorite/folder/delete").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"folderId\":100}"))
                .andExpect(jsonPath("$.code").value("00000"));

        verify(folderService).deleteFolder(USER_ID, 100L);
    }

    @Test
    void shouldReturnBadRequestWhenDeleteFolderIdMissing() throws Exception {
        mockMvc.perform(post("/api/favorite/folder/delete").contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(folderService, currentUserProvider);
    }

    @Test
    void shouldSortFoldersAndPassOrder() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(folderService.sortFolders(eq(USER_ID), any(FolderSortRequest.class)))
                .thenReturn(Arrays.asList(
                        folderVO(20L, "夹二", FavoriteVisibility.PRIVATE, false, 0, 1L, null),
                        folderVO(10L, "默认收藏夹", FavoriteVisibility.PRIVATE, true, 1, 2L, null)));

        mockMvc.perform(post("/api/favorite/folder/sort").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"folderIds\":[\"20\",10]}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data[0].folderId").value("20"))
                .andExpect(jsonPath("$.data[1].folderId").value("10"));

        ArgumentCaptor<FolderSortRequest> captor = ArgumentCaptor.forClass(FolderSortRequest.class);
        verify(folderService).sortFolders(eq(USER_ID), captor.capture());
        assertEquals(Arrays.asList(20L, 10L), captor.getValue().getFolderIds());
    }

    @Test
    void shouldReturnBadRequestWhenSortFolderIdsExceedLimit() throws Exception {
        mockMvc.perform(post("/api/favorite/folder/sort").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"folderIds\":[" + "1,".repeat(20) + "1]}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(folderService, currentUserProvider);
    }

    @Test
    void shouldReturnInvalidFolderSortWhenSortRejectedByService() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(folderService.sortFolders(eq(USER_ID), any(FolderSortRequest.class)))
                .thenThrow(new BizException(FavoriteErrorCode.INVALID_FOLDER_SORT));

        mockMvc.perform(post("/api/favorite/folder/sort").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"folderIds\":[1,1]}"))
                .andExpect(jsonPath("$.code").value("A14008"));
    }

    @Test
    void shouldListPublicFolders() throws Exception {
        when(folderService.listPublicFolders(2L)).thenReturn(Collections.singletonList(
                folderVO(FOLDER_ID, "公开夹", FavoriteVisibility.PUBLIC, false, 0, 3L, null)));

        mockMvc.perform(get("/api/favorite/folder/public/list").param("userId", "2"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data[0].folderId").value(String.valueOf(FOLDER_ID)))
                .andExpect(jsonPath("$.data[0].visibility").value("PUBLIC"));
        verifyNoInteractions(currentUserProvider);
    }

    @Test
    void shouldReturnBadRequestWhenPublicListUserIdMissing() throws Exception {
        mockMvc.perform(get("/api/favorite/folder/public/list"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(folderService, currentUserProvider);
    }

    private static FavoriteFolderVO folderVO(Long folderId, String name, FavoriteVisibility visibility,
                                             Boolean isDefault, Integer sortOrder, long itemCount,
                                             Boolean containsTarget) {
        return FavoriteFolderVO.builder()
                .folderId(folderId)
                .name(name)
                .description("简介")
                .visibility(visibility)
                .defaultFlag(isDefault)
                .sortOrder(sortOrder)
                .itemCount(itemCount)
                .containsTarget(containsTarget)
                .build();
    }
}
