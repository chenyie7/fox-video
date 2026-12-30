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
import com.chenyie7.fox.service.interaction.dto.FavoriteAddRequest;
import com.chenyie7.fox.service.interaction.dto.FavoriteItemQuery;
import com.chenyie7.fox.service.interaction.dto.FavoriteRemoveRequest;
import com.chenyie7.fox.service.interaction.enums.FavoriteTargetTypeEnum;
import com.chenyie7.fox.service.interaction.exception.FavoriteErrorCodeEnum;
import com.chenyie7.fox.service.interaction.service.FavoriteFolderService;
import com.chenyie7.fox.service.interaction.service.FavoriteService;
import com.chenyie7.fox.service.interaction.vo.FavoriteItemPageVO;
import com.chenyie7.fox.service.interaction.vo.FavoriteItemVO;
import com.chenyie7.fox.service.interaction.vo.FavoriteStatusVO;
import com.chenyie7.fox.service.user.security.CurrentUserProvider;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * FavoriteControllerTest。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
class FavoriteControllerTest {

    private static final Long USER_ID = 1L;

    private MockMvc mockMvc;

    private FavoriteService favoriteService;

    private FavoriteFolderService folderService;

    private CurrentUserProvider currentUserProvider;

    @BeforeEach
    void setUp() {
        favoriteService = mock(FavoriteService.class);
        folderService = mock(FavoriteFolderService.class);
        currentUserProvider = mock(CurrentUserProvider.class);
        mockMvc = MockMvcSupport.build(
                new FavoriteController(favoriteService, folderService, currentUserProvider));
    }

    @Test
    void shouldAddFavoriteAndReturnStatus() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(favoriteService.addFavorite(eq(USER_ID), any(FavoriteAddRequest.class)))
                .thenReturn(statusVO(true, 3L, Arrays.asList(10L, 20L)));

        mockMvc.perform(post("/api/favorite/add").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"VIDEO\",\"targetId\":100,\"folderIds\":[\"10\",20]}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.favorited").value(true))
                .andExpect(jsonPath("$.data.favoriteCount").value(3))
                .andExpect(jsonPath("$.data.folderIds[0]").value("10"))
                .andExpect(jsonPath("$.data.folderIds[1]").value("20"));

        ArgumentCaptor<FavoriteAddRequest> captor = ArgumentCaptor.forClass(FavoriteAddRequest.class);
        verify(favoriteService).addFavorite(eq(USER_ID), captor.capture());
        assertEquals(FavoriteTargetTypeEnum.VIDEO, captor.getValue().getTargetType());
        assertEquals(100L, captor.getValue().getTargetId());
        assertEquals(Arrays.asList(10L, 20L), captor.getValue().getFolderIds());
    }

    @Test
    void shouldReturnBadRequestWhenAddMissingTargetTypeOrTargetId() throws Exception {
        mockMvc.perform(post("/api/favorite/add").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetId\":100}"))
                .andExpect(jsonPath("$.code").value("A10000"));
        mockMvc.perform(post("/api/favorite/add").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"VIDEO\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(favoriteService, currentUserProvider);
    }

    @Test
    void shouldReturnBadRequestWhenAddTargetTypeInvalid() throws Exception {
        mockMvc.perform(post("/api/favorite/add").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"AUDIO\",\"targetId\":100}"))
                .andExpect(jsonPath("$.code").value("A10000"))
                .andExpect(jsonPath("$.message").value("请求参数错误"));

        verifyNoInteractions(favoriteService, currentUserProvider);
    }

    @Test
    void shouldReturnTargetNotFoundWhenAddRejectedByService() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(favoriteService.addFavorite(eq(USER_ID), any(FavoriteAddRequest.class)))
                .thenThrow(new BizException(FavoriteErrorCodeEnum.TARGET_NOT_FOUND));

        mockMvc.perform(post("/api/favorite/add").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"VIDEO\",\"targetId\":100}"))
                .andExpect(jsonPath("$.code").value("A14007"));
    }

    @Test
    void shouldRemoveFavoriteAndReturnStatus() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(favoriteService.removeFavorite(eq(USER_ID), any(FavoriteRemoveRequest.class)))
                .thenReturn(statusVO(false, 2L, Collections.emptyList()));

        mockMvc.perform(post("/api/favorite/remove").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"VIDEO\",\"targetId\":100}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.favorited").value(false))
                .andExpect(jsonPath("$.data.favoriteCount").value(2))
                .andExpect(jsonPath("$.data.folderIds").isEmpty());

        ArgumentCaptor<FavoriteRemoveRequest> captor = ArgumentCaptor.forClass(FavoriteRemoveRequest.class);
        verify(favoriteService).removeFavorite(eq(USER_ID), captor.capture());
        assertEquals(100L, captor.getValue().getTargetId());
        assertNull(captor.getValue().getFolderIds());
    }

    @Test
    void shouldReturnBadRequestWhenRemoveMissingRequiredFields() throws Exception {
        mockMvc.perform(post("/api/favorite/remove").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetId\":100}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(favoriteService, currentUserProvider);
    }

    @Test
    void shouldReturnBadRequestWhenAddFolderIdsExceedLimit() throws Exception {
        mockMvc.perform(post("/api/favorite/add").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"VIDEO\",\"targetId\":100,\"folderIds\":["
                                + "1,".repeat(20) + "1]}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(favoriteService, currentUserProvider);
    }

    @Test
    void shouldReturnBadRequestWhenRemoveFolderIdsExceedLimit() throws Exception {
        mockMvc.perform(post("/api/favorite/remove").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"VIDEO\",\"targetId\":100,\"folderIds\":["
                                + "1,".repeat(20) + "1]}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(favoriteService, currentUserProvider);
    }

    @Test
    void shouldGetFavoriteStatus() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(favoriteService.getStatus(USER_ID, FavoriteTargetTypeEnum.VIDEO, 100L))
                .thenReturn(statusVO(true, 5L, Collections.singletonList(10L)));

        mockMvc.perform(get("/api/favorite/status").param("targetType", "VIDEO").param("targetId", "100"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.favorited").value(true))
                .andExpect(jsonPath("$.data.favoriteCount").value(5))
                .andExpect(jsonPath("$.data.folderIds[0]").value("10"));
    }

    @Test
    void shouldReturnBadRequestWhenStatusMissingParams() throws Exception {
        mockMvc.perform(get("/api/favorite/status").param("targetId", "100"))
                .andExpect(jsonPath("$.code").value("A10000"));
        mockMvc.perform(get("/api/favorite/status").param("targetType", "VIDEO"))
                .andExpect(jsonPath("$.code").value("A10000"));
        mockMvc.perform(get("/api/favorite/status").param("targetType", " ").param("targetId", "100"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(favoriteService, currentUserProvider);
    }

    @Test
    void shouldReturnBadRequestWhenStatusTargetTypeEmpty() throws Exception {
        mockMvc.perform(get("/api/favorite/status").param("targetType", "").param("targetId", "100"))
                .andExpect(jsonPath("$.code").value("A10000"))
                .andExpect(jsonPath("$.message").value("请求参数错误"));

        verifyNoInteractions(favoriteService, currentUserProvider);
    }

    @Test
    void shouldReturnBadRequestWhenStatusTargetTypeInvalid() throws Exception {
        mockMvc.perform(get("/api/favorite/status").param("targetType", "AUDIO").param("targetId", "100"))
                .andExpect(jsonPath("$.code").value("A10000"))
                .andExpect(jsonPath("$.message").value("请求参数错误"));

        verifyNoInteractions(favoriteService, currentUserProvider);
    }

    @Test
    void shouldListFolderItemsWithPagination() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        LocalDateTime favoriteTime = LocalDateTime.of(2026, 12, 27, 10, 0, 0);
        FavoriteItemVO item = FavoriteItemVO.builder()
                .targetType("VIDEO")
                .targetId(100L)
                .favoriteTime(favoriteTime)
                .build();
        FavoriteItemPageVO page = FavoriteItemPageVO.builder()
                .records(Collections.singletonList(item))
                .total(1L)
                .pageNum(1L)
                .pageSize(20L)
                .folderId(10L)
                .itemCount(1L)
                .build();
        when(folderService.listFolderItems(eq(USER_ID), any(FavoriteItemQuery.class))).thenReturn(page);

        mockMvc.perform(get("/api/favorite/item/list")
                        .param("folderId", "10")
                        .param("pageNum", "1")
                        .param("pageSize", "20"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.records[0].targetType").value("VIDEO"))
                .andExpect(jsonPath("$.data.records[0].targetId").value("100"))
                .andExpect(jsonPath("$.data.records[0].favoriteTime").exists())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.pageNum").value(1))
                .andExpect(jsonPath("$.data.pageSize").value(20))
                .andExpect(jsonPath("$.data.folderId").value("10"))
                .andExpect(jsonPath("$.data.itemCount").value(1));

        ArgumentCaptor<FavoriteItemQuery> captor = ArgumentCaptor.forClass(FavoriteItemQuery.class);
        verify(folderService).listFolderItems(eq(USER_ID), captor.capture());
        assertEquals(10L, captor.getValue().getFolderId());
        assertEquals(1, captor.getValue().getPageNum());
        assertEquals(20, captor.getValue().getPageSize());
    }

    @Test
    void shouldUseDefaultPaginationWhenPageParamsMissing() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(folderService.listFolderItems(eq(USER_ID), any(FavoriteItemQuery.class)))
                .thenReturn(FavoriteItemPageVO.builder()
                        .records(Collections.emptyList())
                        .total(0L)
                        .pageNum(1L)
                        .pageSize(20L)
                        .folderId(10L)
                        .itemCount(0L)
                        .build());

        mockMvc.perform(get("/api/favorite/item/list").param("folderId", "10"))
                .andExpect(jsonPath("$.code").value("00000"));

        ArgumentCaptor<FavoriteItemQuery> captor = ArgumentCaptor.forClass(FavoriteItemQuery.class);
        verify(folderService).listFolderItems(eq(USER_ID), captor.capture());
        assertEquals(1, captor.getValue().getPageNum());
        assertEquals(20, captor.getValue().getPageSize());
    }

    @Test
    void shouldReturnBadRequestWhenItemListFolderIdMissing() throws Exception {
        mockMvc.perform(get("/api/favorite/item/list"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(folderService, currentUserProvider);
    }

    @Test
    void shouldReturnBadRequestWhenItemListPageSizeExceedsLimit() throws Exception {
        mockMvc.perform(get("/api/favorite/item/list").param("folderId", "10").param("pageSize", "101"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(folderService, currentUserProvider);
    }

    @Test
    void shouldReturnFolderNotFoundWhenItemListRejectedByService() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(folderService.listFolderItems(eq(USER_ID), any(FavoriteItemQuery.class)))
                .thenThrow(new BizException(FavoriteErrorCodeEnum.FOLDER_NOT_FOUND));

        mockMvc.perform(get("/api/favorite/item/list").param("folderId", "10"))
                .andExpect(jsonPath("$.code").value("A14001"));
    }

    private static FavoriteStatusVO statusVO(boolean favorited, long favoriteCount,
                                             java.util.List<Long> folderIds) {
        return FavoriteStatusVO.builder()
                .favorited(favorited)
                .favoriteCount(favoriteCount)
                .folderIds(folderIds)
                .build();
    }
}
