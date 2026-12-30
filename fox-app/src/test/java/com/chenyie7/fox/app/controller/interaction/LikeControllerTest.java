package com.chenyie7.fox.app.controller.interaction;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.framework.config.JacksonConfig;
import com.chenyie7.fox.framework.exception.GlobalExceptionHandler;
import com.chenyie7.fox.service.interaction.enums.LikeTargetTypeEnum;
import com.chenyie7.fox.service.interaction.exception.LikeErrorCodeEnum;
import com.chenyie7.fox.service.interaction.service.LikeService;
import com.chenyie7.fox.service.interaction.vo.LikeStatusVO;
import com.chenyie7.fox.service.user.security.CurrentUserProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

/**
 * {@link LikeController} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
class LikeControllerTest {

    private static final Long USER_ID = 1L;
    private static final Long TARGET_ID = 123L;

    private MockMvc mockMvc;

    private LikeService likeService;

    private CurrentUserProvider currentUserProvider;

    @BeforeEach
    void setUp() {
        likeService = mock(LikeService.class);
        currentUserProvider = mock(CurrentUserProvider.class);
        JsonMapper.Builder builder = JsonMapper.builder();
        JacksonConfig.configureLongToString(builder);
        mockMvc = MockMvcBuilders.standaloneSetup(new LikeController(likeService, currentUserProvider))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new JacksonJsonHttpMessageConverter(builder))
                .build();
    }

    @Test
    void shouldLikeAndReturnStatusWhenLikeRequestValid() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(likeService.like(USER_ID, LikeTargetTypeEnum.VIDEO, TARGET_ID)).thenReturn(LikeStatusVO.of(true, 5L));

        mockMvc.perform(post("/api/like/like").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"VIDEO\",\"targetId\":123}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.liked").value(true))
                .andExpect(jsonPath("$.data.likeCount").value(5))
                .andExpect(jsonPath("$.data.targetId").doesNotExist());

        verify(likeService).like(USER_ID, LikeTargetTypeEnum.VIDEO, TARGET_ID);
    }

    @Test
    void shouldUnlikeAndReturnStatusWhenUnlikeRequestValid() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(likeService.unlike(USER_ID, LikeTargetTypeEnum.VIDEO, TARGET_ID)).thenReturn(LikeStatusVO.of(false, 4L));

        mockMvc.perform(post("/api/like/unlike").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"VIDEO\",\"targetId\":123}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.liked").value(false))
                .andExpect(jsonPath("$.data.likeCount").value(4))
                .andExpect(jsonPath("$.data.targetId").doesNotExist());

        verify(likeService).unlike(USER_ID, LikeTargetTypeEnum.VIDEO, TARGET_ID);
    }

    @Test
    void shouldReturnLikeStatusWhenStatusRequestValid() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(likeService.status(USER_ID, LikeTargetTypeEnum.VIDEO, TARGET_ID)).thenReturn(LikeStatusVO.of(true, 9L));

        mockMvc.perform(get("/api/like/status").param("targetType", "VIDEO").param("targetId", "123"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.liked").value(true))
                .andExpect(jsonPath("$.data.likeCount").value(9));

        verify(likeService).status(USER_ID, LikeTargetTypeEnum.VIDEO, TARGET_ID);
    }

    @Test
    void shouldReturnBadRequestWhenLikeTargetTypeMissing() throws Exception {
        mockMvc.perform(post("/api/like/like").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetId\":123}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(likeService, currentUserProvider);
    }

    @Test
    void shouldReturnBadRequestWhenLikeTargetIdMissing() throws Exception {
        mockMvc.perform(post("/api/like/like").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"VIDEO\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(likeService, currentUserProvider);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"targetType\":\"\",\"targetId\":123}",
            "{\"targetType\":\"   \",\"targetId\":123}",
            "{\"targetType\":\"video\",\"targetId\":123}",
            "{\"targetType\":\" video \",\"targetId\":123}"})
    void shouldReturnBadRequestWhenLikeTargetTypeInvalid(String body) throws Exception {
        mockMvc.perform(post("/api/like/like").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(likeService, currentUserProvider);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"targetType\":\"VIDEO\",\"targetId\":0}",
            "{\"targetType\":\"VIDEO\",\"targetId\":-1}"})
    void shouldReturnBadRequestWhenLikeTargetIdNotPositive(String body) throws Exception {
        mockMvc.perform(post("/api/like/like").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(likeService, currentUserProvider);
    }

    @Test
    void shouldReturnBadRequestWhenUnlikeTargetTypeMissing() throws Exception {
        mockMvc.perform(post("/api/like/unlike").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetId\":123}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(likeService, currentUserProvider);
    }

    @Test
    void shouldReturnBadRequestWhenUnlikeTargetIdMissing() throws Exception {
        mockMvc.perform(post("/api/like/unlike").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"VIDEO\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(likeService, currentUserProvider);
    }

    @Test
    void shouldReturnBizErrorWhenLikeTargetNotLikeable() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(likeService.like(USER_ID, LikeTargetTypeEnum.VIDEO, TARGET_ID))
                .thenThrow(new BizException(LikeErrorCodeEnum.TARGET_NOT_LIKEABLE));

        mockMvc.perform(post("/api/like/like").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"VIDEO\",\"targetId\":123}"))
                .andExpect(jsonPath("$.code").value(LikeErrorCodeEnum.TARGET_NOT_LIKEABLE.getCode()))
                .andExpect(jsonPath("$.message").value(LikeErrorCodeEnum.TARGET_NOT_LIKEABLE.getMessage()));
    }

    @Test
    void shouldReturnBadRequestWhenUnlikeTargetTypeInvalid() throws Exception {
        mockMvc.perform(post("/api/like/unlike").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"UNKNOWN\",\"targetId\":123}"))
                .andExpect(jsonPath("$.code").value("A10000"))
                .andExpect(jsonPath("$.message").value("请求参数错误"));

        verifyNoInteractions(likeService, currentUserProvider);
    }

    @Test
    void shouldReturnBadRequestWhenStatusTargetTypeMissing() throws Exception {
        mockMvc.perform(get("/api/like/status").param("targetId", "123"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(likeService, currentUserProvider);
    }

    @Test
    void shouldReturnBadRequestWhenStatusTargetIdMissing() throws Exception {
        mockMvc.perform(get("/api/like/status").param("targetType", "VIDEO"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(likeService, currentUserProvider);
    }

    @Test
    void shouldReturnBadRequestWhenStatusTargetTypeBlank() throws Exception {
        mockMvc.perform(get("/api/like/status").param("targetType", "   ").param("targetId", "123"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(likeService, currentUserProvider);
    }

    @Test
    void shouldReturnBadRequestWhenStatusTargetTypeEmpty() throws Exception {
        mockMvc.perform(get("/api/like/status").param("targetType", "").param("targetId", "123"))
                .andExpect(jsonPath("$.code").value("A10000"))
                .andExpect(jsonPath("$.message").value("请求参数错误"));

        verifyNoInteractions(likeService, currentUserProvider);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1"})
    void shouldReturnBadRequestWhenStatusTargetIdNotPositive(String targetId) throws Exception {
        mockMvc.perform(get("/api/like/status").param("targetType", "VIDEO").param("targetId", targetId))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(likeService, currentUserProvider);
    }

    @Test
    void shouldReturnBadRequestWhenStatusTargetTypeInvalid() throws Exception {
        mockMvc.perform(get("/api/like/status").param("targetType", "UNKNOWN").param("targetId", "123"))
                .andExpect(jsonPath("$.code").value("A10000"))
                .andExpect(jsonPath("$.message").value("请求参数错误"));

        verifyNoInteractions(likeService, currentUserProvider);
    }

    @Test
    void shouldReturnBadRequestWhenRequestBodyMalformed() throws Exception {
        mockMvc.perform(post("/api/like/like").contentType(MediaType.APPLICATION_JSON).content("{bad-json"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(likeService, currentUserProvider);
    }

    @Test
    void shouldPassTargetTypeAndTargetIdAsLongToService() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(likeService.status(any(), any(), any())).thenReturn(LikeStatusVO.of(false, 0L));

        mockMvc.perform(get("/api/like/status").param("targetType", "VIDEO").param("targetId", "9007199254740993"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.likeCount").value(0));

        verify(likeService).status(USER_ID, LikeTargetTypeEnum.VIDEO, 9007199254740993L);
    }
}
