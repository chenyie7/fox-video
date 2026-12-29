package com.chenyie7.fox.service.video.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.chenyie7.fox.framework.config.JacksonConfig;
import com.chenyie7.fox.framework.exception.GlobalExceptionHandler;
import com.chenyie7.fox.framework.query.PageVO;
import com.chenyie7.fox.service.user.security.CurrentUserProvider;
import com.chenyie7.fox.service.video.dto.MyVideoQuery;
import com.chenyie7.fox.service.video.dto.UserVideoQuery;
import com.chenyie7.fox.service.video.dto.VideoCreateRequest;
import com.chenyie7.fox.service.video.dto.VideoUpdateRequest;
import com.chenyie7.fox.service.video.security.OptionalCurrentUserProvider;
import com.chenyie7.fox.service.video.service.VideoService;
import com.chenyie7.fox.service.video.vo.MyVideoDetailVO;
import com.chenyie7.fox.service.video.vo.MyVideoItemVO;
import com.chenyie7.fox.service.video.vo.PlayUrlVO;
import com.chenyie7.fox.service.video.vo.VideoCardVO;
import com.chenyie7.fox.service.video.vo.VideoCreateVO;
import com.chenyie7.fox.service.video.vo.VideoDetailVO;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

/**
 * {@link VideoController} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
class VideoControllerTest {

    private static final long USER_ID = 100L;

    private static final long VIDEO_ID = 500L;

    private VideoService videoService;

    private CurrentUserProvider currentUserProvider;

    private OptionalCurrentUserProvider optionalCurrentUserProvider;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        videoService = mock(VideoService.class);
        currentUserProvider = mock(CurrentUserProvider.class);
        optionalCurrentUserProvider = mock(OptionalCurrentUserProvider.class);
        JsonMapper.Builder builder = JsonMapper.builder();
        JacksonConfig.configureLongToString(builder);
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new VideoController(videoService, currentUserProvider, optionalCurrentUserProvider))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new JacksonJsonHttpMessageConverter(builder))
                .build();
    }

    @Test
    void shouldCreateDraftWithCurrentUser() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        VideoCreateVO vo = new VideoCreateVO();
        vo.setVideoId(VIDEO_ID);
        when(videoService.create(eq(USER_ID), any(VideoCreateRequest.class))).thenReturn(vo);

        mockMvc.perform(post("/api/video/create").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"标题\",\"intro\":\"简介\",\"categoryId\":5,\"coverFileNo\":\"c\","
                                + "\"sourceFileNo\":\"s\",\"tags\":[\"a\",\"b\"]}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.videoId").isString())
                .andExpect(jsonPath("$.data.videoId").value("500"));

        ArgumentCaptor<VideoCreateRequest> captor = ArgumentCaptor.forClass(VideoCreateRequest.class);
        verify(videoService).create(eq(USER_ID), captor.capture());
        assertEquals("标题", captor.getValue().getTitle());
        assertEquals(List.of("a", "b"), captor.getValue().getTags());
    }

    @Test
    void shouldReturnBadRequestWhenCreateTitleTooLong() throws Exception {
        mockMvc.perform(post("/api/video/create").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"" + "a".repeat(101) + "\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(videoService, currentUserProvider);
    }

    @Test
    void shouldReturnBadRequestWhenCreateIntroTooLong() throws Exception {
        mockMvc.perform(post("/api/video/create").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"intro\":\"" + "a".repeat(2001) + "\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(videoService);
    }

    @Test
    void shouldUpdateVideoWithCurrentUser() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);

        mockMvc.perform(post("/api/video/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"videoId\":500,\"title\":\"标题\",\"intro\":\"\",\"categoryId\":0,"
                                + "\"coverFileNo\":\"c\",\"sourceFileNo\":\"s\",\"tags\":[]}"))
                .andExpect(jsonPath("$.code").value("00000"));

        ArgumentCaptor<VideoUpdateRequest> captor = ArgumentCaptor.forClass(VideoUpdateRequest.class);
        verify(videoService).update(eq(USER_ID), captor.capture());
        assertEquals(VIDEO_ID, captor.getValue().getVideoId());
        assertEquals("标题", captor.getValue().getTitle());
        assertEquals("", captor.getValue().getIntro());
        assertEquals(Collections.emptyList(), captor.getValue().getTags());
    }

    @Test
    void shouldReturnBadRequestWhenUpdateVideoIdMissing() throws Exception {
        mockMvc.perform(post("/api/video/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"标题\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(videoService);
    }

    @Test
    void shouldSubmitWithdrawAndDeleteByVideoId() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);

        mockMvc.perform(post("/api/video/submit").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"videoId\":500}"))
                .andExpect(jsonPath("$.code").value("00000"));
        mockMvc.perform(post("/api/video/withdraw").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"videoId\":500}"))
                .andExpect(jsonPath("$.code").value("00000"));
        mockMvc.perform(post("/api/video/delete").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"videoId\":500}"))
                .andExpect(jsonPath("$.code").value("00000"));

        verify(videoService).submit(USER_ID, VIDEO_ID);
        verify(videoService).withdraw(USER_ID, VIDEO_ID);
        verify(videoService).delete(USER_ID, VIDEO_ID);
    }

    @Test
    void shouldReturnBadRequestWhenSubmitVideoIdMissing() throws Exception {
        mockMvc.perform(post("/api/video/submit").contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(videoService);
    }

    @Test
    void shouldReturnMyDetail() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        MyVideoDetailVO vo = new MyVideoDetailVO();
        vo.setVideoId(VIDEO_ID);
        vo.setTitle("标题");
        vo.setCoverUrl("");
        vo.setTags(List.of("a"));
        vo.setViewCount(3L);
        when(videoService.getMyDetail(USER_ID, VIDEO_ID)).thenReturn(vo);

        mockMvc.perform(get("/api/video/my/detail").param("id", "500"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.videoId").value("500"))
                .andExpect(jsonPath("$.data.coverUrl").value(""))
                .andExpect(jsonPath("$.data.viewCount").value(3));
    }

    @Test
    void shouldReturnBadRequestWhenMyDetailIdMissing() throws Exception {
        mockMvc.perform(get("/api/video/my/detail"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(videoService);
    }

    @Test
    void shouldListMyVideos() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        MyVideoItemVO item = new MyVideoItemVO();
        item.setVideoId(VIDEO_ID);
        when(videoService.listMy(eq(USER_ID), any(MyVideoQuery.class)))
                .thenReturn(PageVO.of(List.of(item), 1L, 1L, 20L));

        mockMvc.perform(post("/api/video/my/list").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pageNum\":1,\"pageSize\":20,\"status\":2}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].videoId").value("500"));

        ArgumentCaptor<MyVideoQuery> captor = ArgumentCaptor.forClass(MyVideoQuery.class);
        verify(videoService).listMy(eq(USER_ID), captor.capture());
        assertEquals(2, captor.getValue().getStatus());
    }

    @Test
    void shouldReturnBadRequestWhenMyListPageSizeOverLimit() throws Exception {
        mockMvc.perform(post("/api/video/my/list").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pageSize\":101}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(videoService);
    }

    @Test
    void shouldReturnPublicDetailWithoutLogin() throws Exception {
        VideoDetailVO vo = new VideoDetailVO();
        vo.setVideoId(VIDEO_ID);
        vo.setTitle("公开");
        when(videoService.getPublicDetail(VIDEO_ID)).thenReturn(vo);

        mockMvc.perform(get("/api/video/detail").param("id", "500"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.title").value("公开"));

        verifyNoInteractions(currentUserProvider, optionalCurrentUserProvider);
    }

    @Test
    void shouldListUserVideosWithoutLogin() throws Exception {
        VideoCardVO card = new VideoCardVO();
        card.setVideoId(VIDEO_ID);
        when(videoService.listByUser(any(UserVideoQuery.class)))
                .thenReturn(PageVO.of(List.of(card), 1L, 1L, 20L));

        mockMvc.perform(post("/api/video/user/list").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":100}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.records[0].videoId").value("500"));

        ArgumentCaptor<UserVideoQuery> captor = ArgumentCaptor.forClass(UserVideoQuery.class);
        verify(videoService).listByUser(captor.capture());
        assertEquals(USER_ID, captor.getValue().getUserId());
    }

    @Test
    void shouldReturnBadRequestWhenUserListUserIdMissing() throws Exception {
        mockMvc.perform(post("/api/video/user/list").contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(videoService);
    }

    @Test
    void shouldReturnPlayUrlWithOptionalUser() throws Exception {
        when(optionalCurrentUserProvider.getUserIdOrNull()).thenReturn(USER_ID);
        PlayUrlVO vo = new PlayUrlVO();
        vo.setPlayUrl("https://play");
        vo.setExpiresInSeconds(7200L);
        when(videoService.getPlayUrl(USER_ID, VIDEO_ID)).thenReturn(vo);

        mockMvc.perform(get("/api/video/play-url").param("id", "500"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.playUrl").value("https://play"))
                .andExpect(jsonPath("$.data.expiresInSeconds").value(7200));

        verifyNoInteractions(currentUserProvider);
    }

    @Test
    void shouldReturnPlayUrlAnonymouslyWhenNotLoggedIn() throws Exception {
        when(optionalCurrentUserProvider.getUserIdOrNull()).thenReturn(null);
        PlayUrlVO vo = new PlayUrlVO();
        vo.setPlayUrl("https://play");
        vo.setExpiresInSeconds(7200L);
        when(videoService.getPlayUrl(null, VIDEO_ID)).thenReturn(vo);

        mockMvc.perform(get("/api/video/play-url").param("id", "500"))
                .andExpect(jsonPath("$.code").value("00000"));
    }

    @Test
    void shouldReturnBadRequestWhenPlayUrlIdMissing() throws Exception {
        mockMvc.perform(get("/api/video/play-url"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(videoService);
    }
}
