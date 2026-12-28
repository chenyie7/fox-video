package com.chenyie7.fox.service.interaction.controller;

import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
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
import com.chenyie7.fox.framework.query.PageVO;
import com.chenyie7.fox.service.interaction.dto.PublishCommentRequest;
import com.chenyie7.fox.service.interaction.dto.ReplyCommentQuery;
import com.chenyie7.fox.service.interaction.dto.ReplyCommentRequest;
import com.chenyie7.fox.service.interaction.dto.RootCommentQuery;
import com.chenyie7.fox.service.interaction.exception.CommentErrorCode;
import com.chenyie7.fox.service.interaction.service.CommentService;
import com.chenyie7.fox.service.interaction.vo.ReplyCommentVO;
import com.chenyie7.fox.service.interaction.vo.RootCommentVO;
import com.chenyie7.fox.service.user.security.CurrentUserProvider;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

class CommentControllerTest {

    private static final Long USER_ID = 1L;

    private static final LocalDateTime CREATE_TIME = LocalDateTime.of(2026, 12, 25, 10, 0, 0);

    private MockMvc mockMvc;

    private CommentService commentService;

    private CurrentUserProvider currentUserProvider;

    @BeforeEach
    void setUp() {
        commentService = mock(CommentService.class);
        currentUserProvider = mock(CurrentUserProvider.class);
        JsonMapper.Builder builder = JsonMapper.builder();
        JacksonConfig.configureLongToString(builder);
        mockMvc = MockMvcBuilders.standaloneSetup(new CommentController(commentService, currentUserProvider))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new JacksonJsonHttpMessageConverter(builder))
                .build();
    }

    @Test
    void shouldPublishCommentWhenVideoIdIsNumber() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(commentService.publish(eq(USER_ID), any(PublishCommentRequest.class))).thenReturn(rootCommentVO());

        mockMvc.perform(post("/api/comment/publish").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"videoId\":123,\"content\":\"hello\"}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.commentId").isString())
                .andExpect(jsonPath("$.data.commentId").value("456"))
                .andExpect(jsonPath("$.data.userId").isString())
                .andExpect(jsonPath("$.data.userId").value("9001"))
                .andExpect(jsonPath("$.data.nickname").value("小明"))
                .andExpect(jsonPath("$.data.avatarUrl").value("https://cdn/avatar.png"))
                .andExpect(jsonPath("$.data.content").value("hello"))
                .andExpect(jsonPath("$.data.createTime").value("2026-12-25T10:00:00"))
                .andExpect(jsonPath("$.data.replyCount").isNumber())
                .andExpect(jsonPath("$.data.replyCount").value(0))
                .andExpect(jsonPath("$.data.previewReplies").isArray())
                .andExpect(jsonPath("$.data.videoId").doesNotExist());

        ArgumentCaptor<PublishCommentRequest> captor = ArgumentCaptor.forClass(PublishCommentRequest.class);
        verify(commentService).publish(eq(USER_ID), captor.capture());
        assertEquals(123L, captor.getValue().getVideoId());
        assertEquals("hello", captor.getValue().getContent());
    }

    @Test
    void shouldPublishCommentWhenVideoIdIsString() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(commentService.publish(eq(USER_ID), any(PublishCommentRequest.class))).thenReturn(rootCommentVO());

        mockMvc.perform(post("/api/comment/publish").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"videoId\":\"123\",\"content\":\"hello\"}"))
                .andExpect(jsonPath("$.code").value("00000"));

        ArgumentCaptor<PublishCommentRequest> captor = ArgumentCaptor.forClass(PublishCommentRequest.class);
        verify(commentService).publish(eq(USER_ID), captor.capture());
        assertEquals(123L, captor.getValue().getVideoId());
    }

    @Test
    void shouldReturnBadRequestWhenPublishContentBlank() throws Exception {
        mockMvc.perform(post("/api/comment/publish").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"videoId\":123,\"content\":\"   \"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(commentService, currentUserProvider);
    }

    @Test
    void shouldReturnBadRequestWhenPublishContentTooLong() throws Exception {
        mockMvc.perform(post("/api/comment/publish").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"videoId\":123,\"content\":\"" + "a".repeat(1001) + "\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(commentService, currentUserProvider);
    }

    @Test
    void shouldReturnBadRequestWhenPublishVideoIdMissing() throws Exception {
        mockMvc.perform(post("/api/comment/publish").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"hello\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(commentService, currentUserProvider);
    }

    @Test
    void shouldReturnTargetNotFoundWhenPublishRejectedByService() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        when(commentService.publish(eq(USER_ID), any(PublishCommentRequest.class)))
                .thenThrow(new BizException(CommentErrorCode.TARGET_NOT_FOUND));

        mockMvc.perform(post("/api/comment/publish").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"videoId\":123,\"content\":\"hello\"}"))
                .andExpect(jsonPath("$.code").value("A14202"));
    }

    @Test
    void shouldReplyCommentWhenIdsAreStrings() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        ReplyCommentVO reply = new ReplyCommentVO();
        reply.setCommentId("789");
        reply.setRootId("456");
        reply.setReplyToId("555");
        reply.setUserId("9001");
        reply.setNickname("小明");
        reply.setAvatarUrl("https://cdn/avatar.png");
        reply.setContent("reply");
        reply.setDeleted(false);
        reply.setReplyToUserId("9002");
        reply.setReplyToNickname("小红");
        reply.setCreateTime(CREATE_TIME);
        when(commentService.reply(eq(USER_ID), any(ReplyCommentRequest.class))).thenReturn(reply);

        mockMvc.perform(post("/api/comment/reply").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rootId\":\"456\",\"replyToId\":\"555\",\"content\":\"reply\"}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.commentId").isString())
                .andExpect(jsonPath("$.data.commentId").value("789"))
                .andExpect(jsonPath("$.data.rootId").isString())
                .andExpect(jsonPath("$.data.rootId").value("456"))
                .andExpect(jsonPath("$.data.replyToId").isString())
                .andExpect(jsonPath("$.data.replyToId").value("555"))
                .andExpect(jsonPath("$.data.userId").isString())
                .andExpect(jsonPath("$.data.userId").value("9001"))
                .andExpect(jsonPath("$.data.nickname").value("小明"))
                .andExpect(jsonPath("$.data.content").value("reply"))
                .andExpect(jsonPath("$.data.deleted").value(false))
                .andExpect(jsonPath("$.data.replyToUserId").isString())
                .andExpect(jsonPath("$.data.replyToUserId").value("9002"))
                .andExpect(jsonPath("$.data.replyToNickname").value("小红"))
                .andExpect(jsonPath("$.data.createTime").value("2026-12-25T10:00:00"));

        ArgumentCaptor<ReplyCommentRequest> captor = ArgumentCaptor.forClass(ReplyCommentRequest.class);
        verify(commentService).reply(eq(USER_ID), captor.capture());
        assertEquals(456L, captor.getValue().getRootId());
        assertEquals(555L, captor.getValue().getReplyToId());
        assertEquals("reply", captor.getValue().getContent());
    }

    @Test
    void shouldReplyDirectlyToRootWhenReplyToIdAbsent() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        ReplyCommentVO reply = new ReplyCommentVO();
        reply.setCommentId("790");
        reply.setContent("reply");
        reply.setDeleted(false);
        when(commentService.reply(eq(USER_ID), any(ReplyCommentRequest.class))).thenReturn(reply);

        mockMvc.perform(post("/api/comment/reply").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rootId\":456,\"content\":\"reply\"}"))
                .andExpect(jsonPath("$.code").value("00000"));

        ArgumentCaptor<ReplyCommentRequest> captor = ArgumentCaptor.forClass(ReplyCommentRequest.class);
        verify(commentService).reply(eq(USER_ID), captor.capture());
        assertEquals(456L, captor.getValue().getRootId());
        assertNull(captor.getValue().getReplyToId());
    }

    @Test
    void shouldReturnBadRequestWhenReplyRequestInvalid() throws Exception {
        mockMvc.perform(post("/api/comment/reply").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"reply\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));
        mockMvc.perform(post("/api/comment/reply").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rootId\":456,\"content\":\" \"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(commentService, currentUserProvider);
    }

    @Test
    void shouldDeleteCommentWhenCommentIdIsString() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);

        mockMvc.perform(post("/api/comment/delete").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"commentId\":\"456\"}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data").doesNotExist());

        verify(commentService).delete(USER_ID, 456L);
    }

    @Test
    void shouldDeleteCommentWhenCommentIdIsNumber() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);

        mockMvc.perform(post("/api/comment/delete").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"commentId\":456}"))
                .andExpect(jsonPath("$.code").value("00000"));

        verify(commentService).delete(USER_ID, 456L);
    }

    @Test
    void shouldReturnBadRequestWhenDeleteCommentIdMissing() throws Exception {
        mockMvc.perform(post("/api/comment/delete").contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(commentService, currentUserProvider);
    }

    @Test
    void shouldReturnNoPermissionWhenDeleteRejectedByService() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(USER_ID);
        doThrow(new BizException(CommentErrorCode.NO_PERMISSION))
                .when(commentService).delete(USER_ID, 456L);

        mockMvc.perform(post("/api/comment/delete").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"commentId\":456}"))
                .andExpect(jsonPath("$.code").value("A14203"));
    }

    @Test
    void shouldListRootCommentsWhenQueryValid() throws Exception {
        ReplyCommentVO preview = new ReplyCommentVO();
        preview.setCommentId("789");
        preview.setRootId("456");
        preview.setUserId("9002");
        preview.setNickname("小红");
        preview.setContent("preview");
        preview.setDeleted(false);
        RootCommentVO root = rootCommentVO();
        root.setReplyCount(3L);
        root.setPreviewReplies(List.of(preview));
        when(commentService.listRoots(any(RootCommentQuery.class)))
                .thenReturn(PageVO.of(List.of(root), 1L, 2L, 10L));

        mockMvc.perform(get("/api/comment/root/list")
                        .param("videoId", "123")
                        .param("pageNum", "2")
                        .param("pageSize", "10"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.pageNum").value(2))
                .andExpect(jsonPath("$.data.pageSize").value(10))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].commentId").isString())
                .andExpect(jsonPath("$.data.records[0].commentId").value("456"))
                .andExpect(jsonPath("$.data.records[0].userId").isString())
                .andExpect(jsonPath("$.data.records[0].replyCount").isNumber())
                .andExpect(jsonPath("$.data.records[0].replyCount").value(3))
                .andExpect(jsonPath("$.data.records[0].previewReplies[0].commentId").isString())
                .andExpect(jsonPath("$.data.records[0].previewReplies[0].commentId").value("789"))
                .andExpect(jsonPath("$.data.records[0].previewReplies[0].userId").isString())
                .andExpect(jsonPath("$.data.records[0].previewReplies[0].userId").value("9002"));

        ArgumentCaptor<RootCommentQuery> captor = ArgumentCaptor.forClass(RootCommentQuery.class);
        verify(commentService).listRoots(captor.capture());
        assertEquals(123L, captor.getValue().getVideoId());
        assertEquals(2, captor.getValue().getPageNum());
        assertEquals(10, captor.getValue().getPageSize());
    }

    @Test
    void shouldUseDefaultPagingWhenListingRootCommentsWithoutPagingParams() throws Exception {
        when(commentService.listRoots(any(RootCommentQuery.class)))
                .thenReturn(PageVO.of(List.of(), 0L, 1L, 20L));

        mockMvc.perform(get("/api/comment/root/list").param("videoId", "123"))
                .andExpect(jsonPath("$.code").value("00000"));

        ArgumentCaptor<RootCommentQuery> captor = ArgumentCaptor.forClass(RootCommentQuery.class);
        verify(commentService).listRoots(captor.capture());
        assertEquals(123L, captor.getValue().getVideoId());
        assertEquals(1, captor.getValue().getPageNum());
        assertEquals(20, captor.getValue().getPageSize());
    }

    @Test
    void shouldReturnBadRequestWhenRootListParamsInvalid() throws Exception {
        mockMvc.perform(get("/api/comment/root/list"))
                .andExpect(jsonPath("$.code").value("A10000"));
        mockMvc.perform(get("/api/comment/root/list").param("videoId", "123").param("pageSize", "101"))
                .andExpect(jsonPath("$.code").value("A10000"));
        mockMvc.perform(get("/api/comment/root/list").param("videoId", "123").param("pageNum", "0"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(commentService);
    }

    @Test
    void shouldListRepliesIncludingDeletedPlaceholderWhenQueryValid() throws Exception {
        ReplyCommentVO live = new ReplyCommentVO();
        live.setCommentId("789");
        live.setRootId("456");
        live.setUserId("9001");
        live.setNickname("小明");
        live.setContent("hi");
        live.setDeleted(false);
        live.setReplyToUserId("9002");
        live.setReplyToNickname("小红");
        live.setCreateTime(CREATE_TIME);
        ReplyCommentVO placeholder = new ReplyCommentVO();
        placeholder.setCommentId("790");
        placeholder.setRootId("456");
        placeholder.setContent(null);
        placeholder.setDeleted(true);
        when(commentService.listReplies(any(ReplyCommentQuery.class)))
                .thenReturn(PageVO.of(List.of(live, placeholder), 2L, 1L, 20L));

        mockMvc.perform(get("/api/comment/reply/list")
                        .param("rootId", "456")
                        .param("pageNum", "1")
                        .param("pageSize", "20"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.pageNum").value(1))
                .andExpect(jsonPath("$.data.pageSize").value(20))
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.records[0].commentId").isString())
                .andExpect(jsonPath("$.data.records[0].commentId").value("789"))
                .andExpect(jsonPath("$.data.records[0].content").value("hi"))
                .andExpect(jsonPath("$.data.records[0].deleted").value(false))
                .andExpect(jsonPath("$.data.records[0].replyToUserId").isString())
                .andExpect(jsonPath("$.data.records[0].replyToUserId").value("9002"))
                .andExpect(jsonPath("$.data.records[1].deleted").value(true))
                .andExpect(jsonPath("$.data.records[1].content").value(nullValue()));

        ArgumentCaptor<ReplyCommentQuery> captor = ArgumentCaptor.forClass(ReplyCommentQuery.class);
        verify(commentService).listReplies(captor.capture());
        assertEquals(456L, captor.getValue().getRootId());
        assertEquals(1, captor.getValue().getPageNum());
        assertEquals(20, captor.getValue().getPageSize());
    }

    @Test
    void shouldReturnCommentNotFoundWhenReplyListRootMissing() throws Exception {
        when(commentService.listReplies(any(ReplyCommentQuery.class)))
                .thenThrow(new BizException(CommentErrorCode.COMMENT_NOT_FOUND));

        mockMvc.perform(get("/api/comment/reply/list").param("rootId", "456"))
                .andExpect(jsonPath("$.code").value("A14201"));
    }

    @Test
    void shouldReturnBadRequestWhenReplyListParamsInvalid() throws Exception {
        mockMvc.perform(get("/api/comment/reply/list"))
                .andExpect(jsonPath("$.code").value("A10000"));
        mockMvc.perform(get("/api/comment/reply/list").param("rootId", "456").param("pageSize", "101"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(commentService);
    }

    private RootCommentVO rootCommentVO() {
        RootCommentVO vo = new RootCommentVO();
        vo.setCommentId("456");
        vo.setUserId("9001");
        vo.setNickname("小明");
        vo.setAvatarUrl("https://cdn/avatar.png");
        vo.setContent("hello");
        vo.setCreateTime(CREATE_TIME);
        vo.setReplyCount(0L);
        vo.setPreviewReplies(List.of());
        return vo;
    }
}
