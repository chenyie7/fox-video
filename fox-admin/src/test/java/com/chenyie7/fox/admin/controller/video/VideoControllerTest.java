package com.chenyie7.fox.admin.controller.video;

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
import com.chenyie7.fox.framework.query.PageVO;
import com.chenyie7.fox.service.admin.security.CurrentAdminProvider;
import com.chenyie7.fox.service.video.dto.AdminVideoQuery;
import com.chenyie7.fox.service.video.service.AdminVideoService;
import com.chenyie7.fox.service.video.vo.AdminVideoAuthorVO;
import com.chenyie7.fox.service.video.vo.AdminVideoDetailVO;
import com.chenyie7.fox.service.video.vo.AdminVideoItemVO;
import com.chenyie7.fox.service.video.vo.PlayUrlVO;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * {@link VideoController} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
class VideoControllerTest {

    private static final long ADMIN_ID = 900L;

    private static final long VIDEO_ID = 500L;

    private AdminVideoService adminVideoService;

    private CurrentAdminProvider currentAdminProvider;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        adminVideoService = mock(AdminVideoService.class);
        currentAdminProvider = mock(CurrentAdminProvider.class);
        mockMvc = MockMvcSupport.build(new VideoController(adminVideoService, currentAdminProvider));
    }

    @Test
    void shouldListVideos() throws Exception {
        AdminVideoItemVO item = new AdminVideoItemVO();
        item.setVideoId(VIDEO_ID);
        item.setTitle("标题");
        item.setStatus(1);
        AdminVideoAuthorVO author = new AdminVideoAuthorVO();
        author.setUserId(100L);
        author.setNickname("作者");
        item.setAuthor(author);
        when(adminVideoService.list(any(AdminVideoQuery.class)))
                .thenReturn(PageVO.of(List.of(item), 1L, 1L, 20L));

        mockMvc.perform(post("/admin/video/list").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pageNum\":1,\"pageSize\":20,\"status\":1,\"categoryId\":5,\"userId\":100}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].videoId").value("500"))
                .andExpect(jsonPath("$.data.records[0].author.nickname").value("作者"));

        ArgumentCaptor<AdminVideoQuery> captor = ArgumentCaptor.forClass(AdminVideoQuery.class);
        verify(adminVideoService).list(captor.capture());
        assertEquals(1, captor.getValue().getStatus());
        assertEquals(5L, captor.getValue().getCategoryId());
        assertEquals(100L, captor.getValue().getUserId());
    }

    @Test
    void shouldReturnBadRequestWhenListPageSizeOverLimit() throws Exception {
        mockMvc.perform(post("/admin/video/list").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pageSize\":101}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminVideoService);
    }

    @Test
    void shouldReturnVideoDetail() throws Exception {
        AdminVideoDetailVO detail = new AdminVideoDetailVO();
        detail.setVideoId(VIDEO_ID);
        detail.setTitle("标题");
        detail.setVersion(3);
        when(adminVideoService.detail(VIDEO_ID)).thenReturn(detail);

        mockMvc.perform(get("/admin/video/detail").param("id", "500"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.videoId").value("500"))
                .andExpect(jsonPath("$.data.version").value(3));

        verifyNoInteractions(currentAdminProvider);
    }

    @Test
    void shouldReturnBadRequestWhenDetailIdMissing() throws Exception {
        mockMvc.perform(get("/admin/video/detail"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminVideoService);
    }

    @Test
    void shouldReturnPlayUrl() throws Exception {
        PlayUrlVO vo = new PlayUrlVO();
        vo.setPlayUrl("https://play");
        vo.setExpiresInSeconds(7200L);
        when(adminVideoService.getPlayUrl(VIDEO_ID)).thenReturn(vo);

        mockMvc.perform(get("/admin/video/play-url").param("id", "500"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.playUrl").value("https://play"))
                .andExpect(jsonPath("$.data.expiresInSeconds").value(7200));
    }

    @Test
    void shouldReturnBadRequestWhenPlayUrlIdMissing() throws Exception {
        mockMvc.perform(get("/admin/video/play-url"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminVideoService);
    }

    @Test
    void shouldApproveWithCurrentAdmin() throws Exception {
        when(currentAdminProvider.getAdminId()).thenReturn(ADMIN_ID);

        mockMvc.perform(post("/admin/video/approve").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"videoId\":500,\"version\":3}"))
                .andExpect(jsonPath("$.code").value("00000"));

        verify(adminVideoService).approve(ADMIN_ID, VIDEO_ID, 3);
    }

    @Test
    void shouldReturnBadRequestWhenApproveVersionMissing() throws Exception {
        mockMvc.perform(post("/admin/video/approve").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"videoId\":500}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminVideoService, currentAdminProvider);
    }

    @Test
    void shouldRejectWithReasonAndCurrentAdmin() throws Exception {
        when(currentAdminProvider.getAdminId()).thenReturn(ADMIN_ID);

        mockMvc.perform(post("/admin/video/reject").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"videoId\":500,\"version\":3,\"reason\":\"不符合规范\"}"))
                .andExpect(jsonPath("$.code").value("00000"));

        verify(adminVideoService).reject(ADMIN_ID, VIDEO_ID, 3, "不符合规范");
    }

    @Test
    void shouldReturnBadRequestWhenRejectReasonBlank() throws Exception {
        mockMvc.perform(post("/admin/video/reject").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"videoId\":500,\"version\":3,\"reason\":\"   \"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminVideoService);
    }

    @Test
    void shouldReturnBadRequestWhenRejectReasonMissing() throws Exception {
        mockMvc.perform(post("/admin/video/reject").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"videoId\":500,\"version\":3}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminVideoService);
    }

    @Test
    void shouldTakedownWithReasonAndCurrentAdmin() throws Exception {
        when(currentAdminProvider.getAdminId()).thenReturn(ADMIN_ID);

        mockMvc.perform(post("/admin/video/takedown").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"videoId\":500,\"version\":4,\"reason\":\"违规\"}"))
                .andExpect(jsonPath("$.code").value("00000"));

        verify(adminVideoService).takedown(ADMIN_ID, VIDEO_ID, 4, "违规");
    }

    @Test
    void shouldReturnBadRequestWhenTakedownReasonBlank() throws Exception {
        mockMvc.perform(post("/admin/video/takedown").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"videoId\":500,\"version\":4,\"reason\":\"\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminVideoService);
    }

    @Test
    void shouldRelistWithCurrentAdmin() throws Exception {
        when(currentAdminProvider.getAdminId()).thenReturn(ADMIN_ID);

        mockMvc.perform(post("/admin/video/relist").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"videoId\":500,\"version\":5}"))
                .andExpect(jsonPath("$.code").value("00000"));

        verify(adminVideoService).relist(ADMIN_ID, VIDEO_ID, 5);
    }

    @Test
    void shouldReturnBadRequestWhenRelistVideoIdMissing() throws Exception {
        mockMvc.perform(post("/admin/video/relist").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":5}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(adminVideoService);
    }
}
