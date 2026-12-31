package com.chenyie7.fox.service.interaction.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCodeEnum;
import com.chenyie7.fox.framework.query.PageVO;
import com.chenyie7.fox.service.config.enums.SystemConfigKeyEnum;
import com.chenyie7.fox.service.config.service.SystemConfigService;
import com.chenyie7.fox.service.interaction.api.CommentTargetResolver;
import com.chenyie7.fox.service.interaction.dto.PublishCommentRequest;
import com.chenyie7.fox.service.interaction.dto.ReplyCommentQuery;
import com.chenyie7.fox.service.interaction.dto.ReplyCommentRequest;
import com.chenyie7.fox.service.interaction.dto.RootCommentQuery;
import com.chenyie7.fox.service.interaction.entity.Comment;
import com.chenyie7.fox.service.interaction.exception.CommentErrorCodeEnum;
import com.chenyie7.fox.service.interaction.mapper.CommentMapper;
import com.chenyie7.fox.service.interaction.vo.ReplyCommentVO;
import com.chenyie7.fox.service.interaction.vo.RootCommentVO;
import com.chenyie7.fox.service.user.api.UserBrief;
import com.chenyie7.fox.service.user.api.UserQueryApi;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 25, 10, 0, 0);

    private static final Long VIDEO_ID = 10L;

    private static final Long ROOT_ID = 100L;

    private static final Long REPLY_ID = 200L;

    @Mock
    private CommentMapper commentMapper;

    @Mock
    private UserQueryApi userQueryApi;

    @Mock
    private ObjectProvider<CommentTargetResolver> targetResolverProvider;

    @Mock
    private CommentTargetResolver targetResolver;

    @Mock
    private SystemConfigService systemConfigService;

    private CommentService commentService;

    @BeforeEach
    void setUp() {
        lenient().when(systemConfigService.getInt(SystemConfigKeyEnum.COMMENT_CONTENT_MAX_LENGTH))
                .thenReturn(1000);
        commentService = new CommentService(commentMapper, userQueryApi, targetResolverProvider,
                systemConfigService);
    }

    // ---------- publish ----------

    @Test
    void shouldPublishRootCommentWithTrimmedContentAndAuthorBrief() {
        when(targetResolverProvider.getIfAvailable()).thenReturn(targetResolver);
        when(targetResolver.resolveCommentableOwnerId(VIDEO_ID)).thenReturn(2L);
        doAnswer(invocation -> {
            Comment inserted = invocation.getArgument(0);
            inserted.setId(ROOT_ID);
            inserted.setCreateTime(NOW);
            return 1;
        }).when(commentMapper).insert(any(Comment.class));
        when(userQueryApi.batchGetByIds(anyCollection())).thenReturn(
                Map.of(1L, brief(9001L, "小明", "https://cdn/a.png")));
        PublishCommentRequest request = publishRequest(VIDEO_ID, "  hello  ");

        RootCommentVO result = commentService.publish(1L, request);

        assertEquals("100", result.getCommentId());
        assertEquals("9001", result.getUserId());
        assertEquals("小明", result.getNickname());
        assertEquals("https://cdn/a.png", result.getAvatarUrl());
        assertEquals("hello", result.getContent());
        assertEquals(NOW, result.getCreateTime());
        assertEquals(0L, result.getReplyCount());
        assertTrue(result.getPreviewReplies().isEmpty());
        ArgumentCaptor<Comment> captor = ArgumentCaptor.forClass(Comment.class);
        verify(commentMapper).insert(captor.capture());
        Comment inserted = captor.getValue();
        assertEquals(VIDEO_ID, inserted.getVideoId());
        assertEquals(1L, inserted.getUserId());
        assertNull(inserted.getRootId());
        assertNull(inserted.getReplyToId());
        assertNull(inserted.getReplyToUserId());
        assertEquals("hello", inserted.getContent());
        assertEquals(0L, inserted.getReplyCount());
        assertFalse(inserted.getDeleted());
    }

    @Test
    void shouldFallbackToDeletedUserWhenPublishAuthorMissing() {
        when(targetResolverProvider.getIfAvailable()).thenReturn(targetResolver);
        when(targetResolver.resolveCommentableOwnerId(VIDEO_ID)).thenReturn(2L);
        doAnswer(invocation -> {
            Comment inserted = invocation.getArgument(0);
            inserted.setId(ROOT_ID);
            inserted.setCreateTime(NOW);
            return 1;
        }).when(commentMapper).insert(any(Comment.class));
        when(userQueryApi.batchGetByIds(anyCollection())).thenReturn(Collections.emptyMap());

        RootCommentVO result = commentService.publish(1L, publishRequest(VIDEO_ID, "hello"));

        assertNull(result.getUserId());
        assertEquals("已注销用户", result.getNickname());
        assertEquals("", result.getAvatarUrl());
    }

    @Test
    void shouldThrowTargetNotFoundWhenPublishWithoutResolverImplementation() {
        PublishCommentRequest request = publishRequest(VIDEO_ID, "hello");

        BizException ex = assertThrows(BizException.class, () -> commentService.publish(1L, request));

        assertEquals(CommentErrorCodeEnum.TARGET_NOT_FOUND.getCode(), ex.getCode());
        verify(commentMapper, never()).insert(any(Comment.class));
        verifyNoInteractions(userQueryApi);
    }

    @Test
    void shouldThrowTargetNotFoundWhenPublishTargetNotCommentable() {
        when(targetResolverProvider.getIfAvailable()).thenReturn(targetResolver);
        when(targetResolver.resolveCommentableOwnerId(VIDEO_ID)).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> commentService.publish(1L, publishRequest(VIDEO_ID, "hello")));

        assertEquals(CommentErrorCodeEnum.TARGET_NOT_FOUND.getCode(), ex.getCode());
        verify(commentMapper, never()).insert(any(Comment.class));
    }

    @Test
    void shouldRejectNullBlankAndOverlongContentWhenPublishing() {
        BizException nullEx = assertThrows(BizException.class,
                () -> commentService.publish(1L, publishRequest(VIDEO_ID, null)));
        BizException blankEx = assertThrows(BizException.class,
                () -> commentService.publish(1L, publishRequest(VIDEO_ID, "   ")));
        BizException longEx = assertThrows(BizException.class,
                () -> commentService.publish(1L, publishRequest(VIDEO_ID, "a".repeat(1001))));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), nullEx.getCode());
        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), blankEx.getCode());
        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), longEx.getCode());
        verifyNoInteractions(targetResolverProvider, commentMapper, userQueryApi);
    }

    @Test
    void shouldRejectNullVideoIdWhenPublishing() {
        BizException ex = assertThrows(BizException.class,
                () -> commentService.publish(1L, publishRequest(null, "hello")));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verifyNoInteractions(commentMapper);
    }

    @Test
    void shouldAcceptContentWithLength1000WhenPublishing() {
        when(targetResolverProvider.getIfAvailable()).thenReturn(targetResolver);
        when(targetResolver.resolveCommentableOwnerId(VIDEO_ID)).thenReturn(2L);
        doAnswer(invocation -> {
            Comment inserted = invocation.getArgument(0);
            inserted.setId(ROOT_ID);
            inserted.setCreateTime(NOW);
            return 1;
        }).when(commentMapper).insert(any(Comment.class));
        when(userQueryApi.batchGetByIds(anyCollection())).thenReturn(Collections.emptyMap());

        RootCommentVO result = commentService.publish(1L, publishRequest(VIDEO_ID, "a".repeat(1000)));

        assertEquals(1000, result.getContent().length());
    }

    @Test
    void shouldRejectContentExceedingConfiguredMaxLengthWhenPublishing() {
        when(systemConfigService.getInt(SystemConfigKeyEnum.COMMENT_CONTENT_MAX_LENGTH)).thenReturn(5);

        BizException ex = assertThrows(BizException.class,
                () -> commentService.publish(1L, publishRequest(VIDEO_ID, "123456")));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verifyNoInteractions(targetResolverProvider, commentMapper, userQueryApi);
    }

    @Test
    void shouldAcceptContentWithinConfiguredMaxLengthWhenPublishing() {
        when(systemConfigService.getInt(SystemConfigKeyEnum.COMMENT_CONTENT_MAX_LENGTH)).thenReturn(5);
        when(targetResolverProvider.getIfAvailable()).thenReturn(targetResolver);
        when(targetResolver.resolveCommentableOwnerId(VIDEO_ID)).thenReturn(2L);
        doAnswer(invocation -> {
            Comment inserted = invocation.getArgument(0);
            inserted.setId(ROOT_ID);
            inserted.setCreateTime(NOW);
            return 1;
        }).when(commentMapper).insert(any(Comment.class));
        when(userQueryApi.batchGetByIds(anyCollection())).thenReturn(Collections.emptyMap());

        RootCommentVO result = commentService.publish(1L, publishRequest(VIDEO_ID, "12345"));

        assertEquals("12345", result.getContent());
    }

    // ---------- reply ----------

    @Test
    void shouldReplyDirectlyToRootAndIncrementReplyCount() {
        stubRootForReply();
        Comment root = root(ROOT_ID, VIDEO_ID, 2L, 2, false);
        when(targetResolver.resolveCommentableOwnerId(VIDEO_ID)).thenReturn(2L);
        when(commentMapper.selectRootForUpdate(ROOT_ID)).thenReturn(root);
        doAnswer(invocation -> {
            Comment inserted = invocation.getArgument(0);
            inserted.setId(REPLY_ID);
            inserted.setCreateTime(NOW);
            return 1;
        }).when(commentMapper).insert(any(Comment.class));
        when(userQueryApi.batchGetByIds(anyCollection())).thenReturn(
                Map.of(5L, brief(9005L, "回复者", "https://cdn/e.png")));

        ReplyCommentVO result = commentService.reply(5L, replyRequest(ROOT_ID, null, " hi "));

        assertEquals("200", result.getCommentId());
        assertEquals("100", result.getRootId());
        assertNull(result.getReplyToId());
        assertEquals("9005", result.getUserId());
        assertEquals("回复者", result.getNickname());
        assertEquals("https://cdn/e.png", result.getAvatarUrl());
        assertEquals("hi", result.getContent());
        assertEquals(Boolean.FALSE, result.getDeleted());
        assertNull(result.getReplyToUserId());
        assertNull(result.getReplyToNickname());
        assertEquals(NOW, result.getCreateTime());
        ArgumentCaptor<Comment> captor = ArgumentCaptor.forClass(Comment.class);
        verify(commentMapper).insert(captor.capture());
        Comment inserted = captor.getValue();
        assertEquals(VIDEO_ID, inserted.getVideoId());
        assertEquals(5L, inserted.getUserId());
        assertEquals(ROOT_ID, inserted.getRootId());
        assertNull(inserted.getReplyToId());
        assertNull(inserted.getReplyToUserId());
        assertEquals("hi", inserted.getContent());
        assertEquals(0L, inserted.getReplyCount());
        assertFalse(inserted.getDeleted());
        verify(commentMapper).incrementRootReplyCount(ROOT_ID);
    }

    @Test
    void shouldReplyToReplyWithinRootAndRecordReplyTarget() {
        Comment root = root(ROOT_ID, VIDEO_ID, 2L, 2, false);
        Comment target = reply(150L, VIDEO_ID, 3L, ROOT_ID, null, null, "target", false);
        when(targetResolverProvider.getIfAvailable()).thenReturn(targetResolver);
        when(commentMapper.selectRootForUpdate(ROOT_ID)).thenReturn(root);
        when(targetResolver.resolveCommentableOwnerId(VIDEO_ID)).thenReturn(2L);
        when(commentMapper.selectReplyForUpdate(150L)).thenReturn(target);
        doAnswer(invocation -> {
            Comment inserted = invocation.getArgument(0);
            inserted.setId(REPLY_ID);
            inserted.setCreateTime(NOW);
            return 1;
        }).when(commentMapper).insert(any(Comment.class));
        Map<Long, UserBrief> users = new HashMap<>();
        users.put(5L, brief(9005L, "回复者", "https://cdn/e.png"));
        users.put(3L, brief(9003L, "目标作者", "https://cdn/c.png"));
        when(userQueryApi.batchGetByIds(anyCollection())).thenReturn(users);

        ReplyCommentVO result = commentService.reply(5L, replyRequest(ROOT_ID, 150L, "hi"));

        assertEquals("200", result.getCommentId());
        assertEquals("150", result.getReplyToId());
        assertEquals("9003", result.getReplyToUserId());
        assertEquals("目标作者", result.getReplyToNickname());
        ArgumentCaptor<Comment> captor = ArgumentCaptor.forClass(Comment.class);
        verify(commentMapper).insert(captor.capture());
        assertEquals(150L, captor.getValue().getReplyToId());
        assertEquals(3L, captor.getValue().getReplyToUserId());
        verify(commentMapper).incrementRootReplyCount(ROOT_ID);
    }

    @Test
    void shouldLockRootBeforeTargetReplyWhenReplyingToReply() {
        Comment root = root(ROOT_ID, VIDEO_ID, 2L, 2, false);
        Comment target = reply(150L, VIDEO_ID, 3L, ROOT_ID, null, null, "target", false);
        when(targetResolverProvider.getIfAvailable()).thenReturn(targetResolver);
        when(commentMapper.selectRootForUpdate(ROOT_ID)).thenReturn(root);
        when(targetResolver.resolveCommentableOwnerId(VIDEO_ID)).thenReturn(2L);
        when(commentMapper.selectReplyForUpdate(150L)).thenReturn(target);
        doAnswer(invocation -> {
            Comment inserted = invocation.getArgument(0);
            inserted.setId(REPLY_ID);
            inserted.setCreateTime(NOW);
            return 1;
        }).when(commentMapper).insert(any(Comment.class));
        when(userQueryApi.batchGetByIds(anyCollection())).thenReturn(Collections.emptyMap());

        commentService.reply(5L, replyRequest(ROOT_ID, 150L, "hi"));

        InOrder order = inOrder(commentMapper);
        order.verify(commentMapper).selectRootForUpdate(ROOT_ID);
        order.verify(commentMapper).selectReplyForUpdate(150L);
        order.verify(commentMapper).insert(any(Comment.class));
        order.verify(commentMapper).incrementRootReplyCount(ROOT_ID);
    }

    @Test
    void shouldFallbackToDeletedUserWhenReplyTargetUserMissing() {
        Comment root = root(ROOT_ID, VIDEO_ID, 2L, 1, false);
        Comment target = reply(150L, VIDEO_ID, 3L, ROOT_ID, null, null, "target", false);
        when(targetResolverProvider.getIfAvailable()).thenReturn(targetResolver);
        when(commentMapper.selectRootForUpdate(ROOT_ID)).thenReturn(root);
        when(targetResolver.resolveCommentableOwnerId(VIDEO_ID)).thenReturn(2L);
        when(commentMapper.selectReplyForUpdate(150L)).thenReturn(target);
        doAnswer(invocation -> {
            Comment inserted = invocation.getArgument(0);
            inserted.setId(REPLY_ID);
            inserted.setCreateTime(NOW);
            return 1;
        }).when(commentMapper).insert(any(Comment.class));
        when(userQueryApi.batchGetByIds(anyCollection())).thenReturn(Collections.emptyMap());

        ReplyCommentVO result = commentService.reply(5L, replyRequest(ROOT_ID, 150L, "hi"));

        assertNull(result.getUserId());
        assertEquals("已注销用户", result.getNickname());
        assertNull(result.getReplyToUserId());
        assertEquals("已注销用户", result.getReplyToNickname());
    }

    @Test
    void shouldThrowCommentNotFoundWhenReplyRootMissing() {
        when(commentMapper.selectRootForUpdate(ROOT_ID)).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> commentService.reply(5L, replyRequest(ROOT_ID, null, "hi")));

        assertEquals(CommentErrorCodeEnum.COMMENT_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(targetResolverProvider, userQueryApi);
        verify(commentMapper, never()).insert(any(Comment.class));
    }

    @Test
    void shouldThrowTargetNotFoundWhenReplyTargetVideoNotCommentable() {
        when(commentMapper.selectRootForUpdate(ROOT_ID)).thenReturn(root(ROOT_ID, VIDEO_ID, 2L, 0, false));
        when(targetResolverProvider.getIfAvailable()).thenReturn(targetResolver);
        when(targetResolver.resolveCommentableOwnerId(VIDEO_ID)).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> commentService.reply(5L, replyRequest(ROOT_ID, null, "hi")));

        assertEquals(CommentErrorCodeEnum.TARGET_NOT_FOUND.getCode(), ex.getCode());
        verify(commentMapper, never()).insert(any(Comment.class));
    }

    @Test
    void shouldThrowTargetNotFoundWhenReplyWithoutResolverImplementation() {
        when(commentMapper.selectRootForUpdate(ROOT_ID)).thenReturn(root(ROOT_ID, VIDEO_ID, 2L, 0, false));

        BizException ex = assertThrows(BizException.class,
                () -> commentService.reply(5L, replyRequest(ROOT_ID, null, "hi")));

        assertEquals(CommentErrorCodeEnum.TARGET_NOT_FOUND.getCode(), ex.getCode());
        verify(commentMapper, never()).insert(any(Comment.class));
    }

    @Test
    void shouldThrowCommentNotFoundWhenReplyTargetMissing() {
        stubReplyPreconditions();
        when(commentMapper.selectReplyForUpdate(150L)).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> commentService.reply(5L, replyRequest(ROOT_ID, 150L, "hi")));

        assertEquals(CommentErrorCodeEnum.COMMENT_NOT_FOUND.getCode(), ex.getCode());
        verify(commentMapper, never()).insert(any(Comment.class));
    }

    @Test
    void shouldThrowCommentNotFoundWhenReplyTargetDeleted() {
        stubReplyPreconditions();
        when(commentMapper.selectReplyForUpdate(150L))
                .thenReturn(reply(150L, VIDEO_ID, 3L, ROOT_ID, null, null, "", true));

        BizException ex = assertThrows(BizException.class,
                () -> commentService.reply(5L, replyRequest(ROOT_ID, 150L, "hi")));

        assertEquals(CommentErrorCodeEnum.COMMENT_NOT_FOUND.getCode(), ex.getCode());
        verify(commentMapper, never()).insert(any(Comment.class));
    }

    @Test
    void shouldThrowCommentNotFoundWhenReplyTargetIsRootComment() {
        stubReplyPreconditions();
        when(commentMapper.selectReplyForUpdate(ROOT_ID)).thenReturn(root(ROOT_ID, VIDEO_ID, 2L, 0, false));

        BizException ex = assertThrows(BizException.class,
                () -> commentService.reply(5L, replyRequest(ROOT_ID, ROOT_ID, "hi")));

        assertEquals(CommentErrorCodeEnum.COMMENT_NOT_FOUND.getCode(), ex.getCode());
        verify(commentMapper, never()).insert(any(Comment.class));
    }

    @Test
    void shouldThrowCommentNotFoundWhenReplyTargetInAnotherRoot() {
        stubReplyPreconditions();
        when(commentMapper.selectReplyForUpdate(150L))
                .thenReturn(reply(150L, VIDEO_ID, 3L, 999L, null, null, "other", false));

        BizException ex = assertThrows(BizException.class,
                () -> commentService.reply(5L, replyRequest(ROOT_ID, 150L, "hi")));

        assertEquals(CommentErrorCodeEnum.COMMENT_NOT_FOUND.getCode(), ex.getCode());
        verify(commentMapper, never()).insert(any(Comment.class));
    }

    @Test
    void shouldThrowCommentNotFoundWhenReplyRootDeletedUnderLock() {
        Comment deletedRoot = root(ROOT_ID, VIDEO_ID, 2L, 0, true);
        when(commentMapper.selectRootForUpdate(ROOT_ID)).thenReturn(deletedRoot);

        BizException ex = assertThrows(BizException.class,
                () -> commentService.reply(5L, replyRequest(ROOT_ID, null, "hi")));

        assertEquals(CommentErrorCodeEnum.COMMENT_NOT_FOUND.getCode(), ex.getCode());
        verify(commentMapper, never()).insert(any(Comment.class));
        verify(commentMapper, never()).incrementRootReplyCount(any());
        verifyNoInteractions(targetResolverProvider, userQueryApi);
    }

    @Test
    void shouldRejectInvalidReplyRequests() {
        BizException nullRootEx = assertThrows(BizException.class,
                () -> commentService.reply(5L, replyRequest(null, null, "hi")));
        BizException blankEx = assertThrows(BizException.class,
                () -> commentService.reply(5L, replyRequest(ROOT_ID, null, "  ")));
        BizException longEx = assertThrows(BizException.class,
                () -> commentService.reply(5L, replyRequest(ROOT_ID, null, "a".repeat(1001))));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), nullRootEx.getCode());
        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), blankEx.getCode());
        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), longEx.getCode());
        verifyNoInteractions(commentMapper);
    }

    @Test
    void shouldRejectReplyContentExceedingConfiguredMaxLength() {
        when(systemConfigService.getInt(SystemConfigKeyEnum.COMMENT_CONTENT_MAX_LENGTH)).thenReturn(5);

        BizException ex = assertThrows(BizException.class,
                () -> commentService.reply(5L, replyRequest(ROOT_ID, null, "123456")));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verifyNoInteractions(commentMapper);
    }

    // ---------- delete ----------

    @Test
    void shouldDeleteRootCommentByAuthorAndMarkWholeFloorDeleted() {
        Comment root = root(ROOT_ID, VIDEO_ID, 1L, 0, false);
        when(commentMapper.selectByIdIncludingDeleted(ROOT_ID)).thenReturn(root);
        when(commentMapper.selectRootForUpdate(ROOT_ID)).thenReturn(root);

        commentService.delete(1L, ROOT_ID);

        verify(commentMapper).deleteRootWithReplies(ROOT_ID);
        verifyNoInteractions(targetResolverProvider, userQueryApi);
        verify(commentMapper, never()).decrementRootReplyCount(any());
    }

    @Test
    void shouldDeleteReplyByAuthorAndDecrementRootReplyCount() {
        Comment root = root(ROOT_ID, VIDEO_ID, 2L, 1, false);
        Comment reply = reply(REPLY_ID, VIDEO_ID, 1L, ROOT_ID, null, null, "hi", false);
        when(commentMapper.selectByIdIncludingDeleted(REPLY_ID)).thenReturn(reply);
        when(commentMapper.selectRootForUpdate(ROOT_ID)).thenReturn(root);
        when(commentMapper.selectReplyForUpdate(REPLY_ID)).thenReturn(reply);
        when(commentMapper.deleteReply(REPLY_ID)).thenReturn(1);

        commentService.delete(1L, REPLY_ID);

        verify(commentMapper).deleteReply(REPLY_ID);
        verify(commentMapper).decrementRootReplyCount(ROOT_ID);
        verifyNoInteractions(targetResolverProvider);
    }

    @Test
    void shouldNotDecrementReplyCountWhenDeleteReplyAffectsNoRows() {
        Comment root = root(ROOT_ID, VIDEO_ID, 2L, 1, false);
        Comment reply = reply(REPLY_ID, VIDEO_ID, 1L, ROOT_ID, null, null, "hi", false);
        when(commentMapper.selectByIdIncludingDeleted(REPLY_ID)).thenReturn(reply);
        when(commentMapper.selectRootForUpdate(ROOT_ID)).thenReturn(root);
        when(commentMapper.selectReplyForUpdate(REPLY_ID)).thenReturn(reply);
        when(commentMapper.deleteReply(REPLY_ID)).thenReturn(0);

        commentService.delete(1L, REPLY_ID);

        verify(commentMapper, never()).decrementRootReplyCount(any());
    }

    @Test
    void shouldSucceedIdempotentlyWhenReplyAlreadyDeletedUnderLock() {
        Comment root = root(ROOT_ID, VIDEO_ID, 2L, 1, false);
        Comment reply = reply(REPLY_ID, VIDEO_ID, 1L, ROOT_ID, null, null, "hi", false);
        when(commentMapper.selectByIdIncludingDeleted(REPLY_ID)).thenReturn(reply);
        when(commentMapper.selectRootForUpdate(ROOT_ID)).thenReturn(root);
        when(commentMapper.selectReplyForUpdate(REPLY_ID))
                .thenReturn(reply(REPLY_ID, VIDEO_ID, 1L, ROOT_ID, null, null, "", true));

        commentService.delete(1L, REPLY_ID);

        verify(commentMapper, never()).deleteReply(any());
        verify(commentMapper, never()).decrementRootReplyCount(any());
    }

    @Test
    void shouldSucceedIdempotentlyWhenDeletingAlreadyDeletedComment() {
        Comment deleted = root(ROOT_ID, VIDEO_ID, 1L, 0, true);
        when(commentMapper.selectByIdIncludingDeleted(ROOT_ID)).thenReturn(deleted);

        commentService.delete(1L, ROOT_ID);

        verify(commentMapper, never()).selectRootForUpdate(any());
        verify(commentMapper, never()).deleteRootWithReplies(any());
    }

    @Test
    void shouldAllowVideoOwnerToDeleteOthersRootComment() {
        Comment root = root(ROOT_ID, VIDEO_ID, 3L, 0, false);
        when(commentMapper.selectByIdIncludingDeleted(ROOT_ID)).thenReturn(root);
        when(targetResolverProvider.getIfAvailable()).thenReturn(targetResolver);
        when(targetResolver.findOwnerId(VIDEO_ID)).thenReturn(1L);
        when(commentMapper.selectRootForUpdate(ROOT_ID)).thenReturn(root);

        commentService.delete(1L, ROOT_ID);

        verify(targetResolver).findOwnerId(VIDEO_ID);
        verify(commentMapper).deleteRootWithReplies(ROOT_ID);
    }

    @Test
    void shouldThrowNoPermissionWhenNonOwnerDeletesOthersComment() {
        Comment root = root(ROOT_ID, VIDEO_ID, 3L, 0, false);
        when(commentMapper.selectByIdIncludingDeleted(ROOT_ID)).thenReturn(root);
        when(targetResolverProvider.getIfAvailable()).thenReturn(targetResolver);
        when(targetResolver.findOwnerId(VIDEO_ID)).thenReturn(2L);

        BizException ex = assertThrows(BizException.class, () -> commentService.delete(1L, ROOT_ID));

        assertEquals(CommentErrorCodeEnum.NO_PERMISSION.getCode(), ex.getCode());
        verify(commentMapper, never()).deleteRootWithReplies(any());
    }

    @Test
    void shouldThrowNoPermissionWhenDeletingOthersCommentWithoutResolver() {
        Comment root = root(ROOT_ID, VIDEO_ID, 3L, 0, false);
        when(commentMapper.selectByIdIncludingDeleted(ROOT_ID)).thenReturn(root);

        BizException ex = assertThrows(BizException.class, () -> commentService.delete(1L, ROOT_ID));

        assertEquals(CommentErrorCodeEnum.NO_PERMISSION.getCode(), ex.getCode());
        verify(commentMapper, never()).deleteRootWithReplies(any());
    }

    @Test
    void shouldThrowNoPermissionWhenVideoOwnerIsUnknown() {
        Comment root = root(ROOT_ID, VIDEO_ID, 3L, 0, false);
        when(commentMapper.selectByIdIncludingDeleted(ROOT_ID)).thenReturn(root);
        when(targetResolverProvider.getIfAvailable()).thenReturn(targetResolver);
        when(targetResolver.findOwnerId(VIDEO_ID)).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> commentService.delete(1L, ROOT_ID));

        assertEquals(CommentErrorCodeEnum.NO_PERMISSION.getCode(), ex.getCode());
    }

    @Test
    void shouldThrowCommentNotFoundWhenDeletingMissingComment() {
        when(commentMapper.selectByIdIncludingDeleted(ROOT_ID)).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> commentService.delete(1L, ROOT_ID));

        assertEquals(CommentErrorCodeEnum.COMMENT_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(targetResolverProvider);
    }

    @Test
    void shouldRejectNullCommentIdWhenDeleting() {
        BizException ex = assertThrows(BizException.class, () -> commentService.delete(1L, null));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verifyNoInteractions(commentMapper);
    }

    @Test
    void shouldSucceedIdempotentlyWhenRootDeletedUnderLock() {
        Comment root = root(ROOT_ID, VIDEO_ID, 1L, 0, false);
        when(commentMapper.selectByIdIncludingDeleted(ROOT_ID)).thenReturn(root);
        when(commentMapper.selectRootForUpdate(ROOT_ID)).thenReturn(root(ROOT_ID, VIDEO_ID, 1L, 0, true));

        commentService.delete(1L, ROOT_ID);

        verify(commentMapper, never()).deleteRootWithReplies(any());
    }

    @Test
    void shouldSucceedIdempotentlyWhenReplyRootDeletedUnderLock() {
        Comment reply = reply(REPLY_ID, VIDEO_ID, 1L, ROOT_ID, null, null, "hi", false);
        when(commentMapper.selectByIdIncludingDeleted(REPLY_ID)).thenReturn(reply);
        when(commentMapper.selectRootForUpdate(ROOT_ID)).thenReturn(root(ROOT_ID, VIDEO_ID, 2L, 1, true));

        commentService.delete(1L, REPLY_ID);

        verify(commentMapper, never()).selectReplyForUpdate(any());
        verify(commentMapper, never()).deleteReply(any());
    }

    @Test
    void shouldThrowCommentNotFoundWhenReplyRootMissingUnderLock() {
        Comment reply = reply(REPLY_ID, VIDEO_ID, 1L, ROOT_ID, null, null, "hi", false);
        when(commentMapper.selectByIdIncludingDeleted(REPLY_ID)).thenReturn(reply);
        when(commentMapper.selectRootForUpdate(ROOT_ID)).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> commentService.delete(1L, REPLY_ID));

        assertEquals(CommentErrorCodeEnum.COMMENT_NOT_FOUND.getCode(), ex.getCode());
        verify(commentMapper, never()).deleteReply(any());
    }

    @Test
    void shouldThrowCommentNotFoundWhenGoodRootButReplyMissingUnderLock() {
        Comment root = root(ROOT_ID, VIDEO_ID, 2L, 1, false);
        Comment reply = reply(REPLY_ID, VIDEO_ID, 1L, ROOT_ID, null, null, "hi", false);
        when(commentMapper.selectByIdIncludingDeleted(REPLY_ID)).thenReturn(reply);
        when(commentMapper.selectRootForUpdate(ROOT_ID)).thenReturn(root);
        when(commentMapper.selectReplyForUpdate(REPLY_ID)).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> commentService.delete(1L, REPLY_ID));

        assertEquals(CommentErrorCodeEnum.COMMENT_NOT_FOUND.getCode(), ex.getCode());
        verify(commentMapper, never()).deleteReply(any());
    }

    @Test
    void shouldThrowCommentNotFoundWhenRootLockReturnsNull() {
        Comment root = root(ROOT_ID, VIDEO_ID, 1L, 0, false);
        when(commentMapper.selectByIdIncludingDeleted(ROOT_ID)).thenReturn(root);
        when(commentMapper.selectRootForUpdate(ROOT_ID)).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> commentService.delete(1L, ROOT_ID));

        assertEquals(CommentErrorCodeEnum.COMMENT_NOT_FOUND.getCode(), ex.getCode());
    }

    // ---------- listRoots ----------

    @Test
    void shouldListRootCommentsWithReplyCountAndPreviewReplies() {
        RootCommentQuery query = rootQuery(VIDEO_ID, 1, 20);
        Comment rootOne = root(100L, VIDEO_ID, 1L, 3, false);
        rootOne.setContent("root-one");
        rootOne.setCreateTime(NOW);
        Comment rootTwo = root(101L, VIDEO_ID, 2L, 0, false);
        rootTwo.setContent("root-two");
        rootTwo.setCreateTime(NOW.minusDays(1));
        Page<Comment> page = new Page<>(1, 20);
        page.setRecords(List.of(rootOne, rootTwo));
        page.setTotal(2);
        when(commentMapper.selectRootPage(any(), eq(VIDEO_ID))).thenReturn(page);
        Comment previewOne = reply(200L, VIDEO_ID, 2L, 100L, null, null, "p1", false);
        previewOne.setCreateTime(NOW);
        Comment placeholder = reply(201L, VIDEO_ID, 3L, 100L, 200L, 2L, "", true);
        placeholder.setCreateTime(NOW.plusSeconds(1));
        when(commentMapper.selectPreviewReplies(eq(List.of(100L, 101L)), eq(2)))
                .thenReturn(List.of(previewOne, placeholder));
        Map<Long, UserBrief> users = new HashMap<>();
        users.put(1L, brief(9001L, "作者一", "https://cdn/1.png"));
        users.put(2L, brief(9002L, "作者二", "https://cdn/2.png"));
        when(userQueryApi.batchGetByIds(anyCollection())).thenReturn(users);

        PageVO<RootCommentVO> result = commentService.listRoots(query);

        assertEquals(1L, result.getPageNum());
        assertEquals(20L, result.getPageSize());
        assertEquals(2L, result.getTotal());
        assertEquals(2, result.getRecords().size());
        RootCommentVO first = result.getRecords().get(0);
        assertEquals("100", first.getCommentId());
        assertEquals("9001", first.getUserId());
        assertEquals("作者一", first.getNickname());
        assertEquals("https://cdn/1.png", first.getAvatarUrl());
        assertEquals("root-one", first.getContent());
        assertEquals(3L, first.getReplyCount());
        assertEquals(NOW, first.getCreateTime());
        assertEquals(2, first.getPreviewReplies().size());
        ReplyCommentVO firstPreview = first.getPreviewReplies().get(0);
        assertEquals("200", firstPreview.getCommentId());
        assertEquals("100", firstPreview.getRootId());
        assertNull(firstPreview.getReplyToId());
        assertEquals("9002", firstPreview.getUserId());
        assertEquals("作者二", firstPreview.getNickname());
        assertEquals("p1", firstPreview.getContent());
        assertEquals(Boolean.FALSE, firstPreview.getDeleted());
        assertNull(firstPreview.getReplyToUserId());
        assertNull(firstPreview.getReplyToNickname());
        ReplyCommentVO placeholderVO = first.getPreviewReplies().get(1);
        assertEquals("201", placeholderVO.getCommentId());
        assertEquals("200", placeholderVO.getReplyToId());
        assertEquals(Boolean.TRUE, placeholderVO.getDeleted());
        assertNull(placeholderVO.getContent());
        assertNull(placeholderVO.getUserId());
        assertEquals("已注销用户", placeholderVO.getNickname());
        assertEquals("", placeholderVO.getAvatarUrl());
        assertEquals("9002", placeholderVO.getReplyToUserId());
        assertEquals("作者二", placeholderVO.getReplyToNickname());
        RootCommentVO second = result.getRecords().get(1);
        assertEquals("101", second.getCommentId());
        assertEquals("9002", second.getUserId());
        assertEquals(0L, second.getReplyCount());
        assertTrue(second.getPreviewReplies().isEmpty());
        verify(userQueryApi).batchGetByIds(anyCollection());
    }

    @Test
    void shouldReturnEmptyRootPageWithoutPreviewQueryWhenNoRoots() {
        RootCommentQuery query = rootQuery(VIDEO_ID, null, null);
        Page<Comment> page = new Page<>(1, 20);
        page.setRecords(Collections.emptyList());
        page.setTotal(0);
        when(commentMapper.selectRootPage(any(), eq(VIDEO_ID))).thenReturn(page);

        PageVO<RootCommentVO> result = commentService.listRoots(query);

        assertTrue(result.getRecords().isEmpty());
        assertEquals(0L, result.getTotal());
        assertEquals(1L, result.getPageNum());
        assertEquals(20L, result.getPageSize());
        verify(commentMapper, never()).selectPreviewReplies(anyCollection(), eq(2));
        verifyNoInteractions(userQueryApi);
    }

    @Test
    void shouldReturnEmptyRootPageWhenMapperReturnsNull() {
        RootCommentQuery query = rootQuery(VIDEO_ID, 1, 20);
        when(commentMapper.selectRootPage(any(), eq(VIDEO_ID))).thenReturn(null);

        PageVO<RootCommentVO> result = commentService.listRoots(query);

        assertTrue(result.getRecords().isEmpty());
        assertEquals(0L, result.getTotal());
        verifyNoInteractions(userQueryApi);
    }

    @Test
    void shouldReturnEmptyPreviewsWhenPreviewQueryReturnsNull() {
        RootCommentQuery query = rootQuery(VIDEO_ID, 1, 20);
        Comment rootOne = root(100L, VIDEO_ID, 1L, 0, false);
        Page<Comment> page = new Page<>(1, 20);
        page.setRecords(List.of(rootOne));
        page.setTotal(1);
        when(commentMapper.selectRootPage(any(), eq(VIDEO_ID))).thenReturn(page);
        when(commentMapper.selectPreviewReplies(eq(List.of(100L)), eq(2))).thenReturn(null);
        when(userQueryApi.batchGetByIds(anyCollection())).thenReturn(Collections.emptyMap());

        PageVO<RootCommentVO> result = commentService.listRoots(query);

        assertEquals(1, result.getRecords().size());
        assertTrue(result.getRecords().get(0).getPreviewReplies().isEmpty());
    }

    @Test
    void shouldRejectNullVideoIdWhenListingRoots() {
        BizException ex = assertThrows(BizException.class,
                () -> commentService.listRoots(rootQuery(null, 1, 20)));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verifyNoInteractions(commentMapper);
    }

    // ---------- listReplies ----------

    @Test
    void shouldListRepliesIncludingDeletedPlaceholderWithUserFallback() {
        ReplyCommentQuery query = replyQuery(ROOT_ID, 2, 10);
        when(commentMapper.selectLiveRootById(ROOT_ID)).thenReturn(root(ROOT_ID, VIDEO_ID, 1L, 2, false));
        Comment live = reply(200L, VIDEO_ID, 1L, ROOT_ID, 150L, 2L, "hi", false);
        live.setCreateTime(NOW);
        Comment placeholder = reply(201L, VIDEO_ID, 3L, ROOT_ID, null, null, "", true);
        placeholder.setCreateTime(NOW.plusSeconds(1));
        Page<Comment> page = new Page<>(2, 10);
        page.setRecords(List.of(live, placeholder));
        page.setTotal(2);
        when(commentMapper.selectReplyPage(any(), eq(ROOT_ID))).thenReturn(page);
        Map<Long, UserBrief> users = new HashMap<>();
        users.put(1L, brief(9001L, "作者一", "https://cdn/1.png"));
        users.put(2L, brief(9002L, "作者二", "https://cdn/2.png"));
        when(userQueryApi.batchGetByIds(anyCollection())).thenReturn(users);

        PageVO<ReplyCommentVO> result = commentService.listReplies(query);

        assertEquals(2L, result.getPageNum());
        assertEquals(10L, result.getPageSize());
        assertEquals(2L, result.getTotal());
        assertEquals(2, result.getRecords().size());
        ReplyCommentVO first = result.getRecords().get(0);
        assertEquals("200", first.getCommentId());
        assertEquals("100", first.getRootId());
        assertEquals("150", first.getReplyToId());
        assertEquals("9001", first.getUserId());
        assertEquals("作者一", first.getNickname());
        assertEquals("hi", first.getContent());
        assertEquals(Boolean.FALSE, first.getDeleted());
        assertEquals("9002", first.getReplyToUserId());
        assertEquals("作者二", first.getReplyToNickname());
        ReplyCommentVO second = result.getRecords().get(1);
        assertEquals("201", second.getCommentId());
        assertEquals(Boolean.TRUE, second.getDeleted());
        assertNull(second.getContent());
        assertNull(second.getUserId());
        assertEquals("已注销用户", second.getNickname());
        assertNull(second.getReplyToUserId());
        assertNull(second.getReplyToNickname());
        assertNotNull(second.getCreateTime());
    }

    @Test
    void shouldThrowCommentNotFoundWhenListingRepliesForMissingRoot() {
        when(commentMapper.selectLiveRootById(ROOT_ID)).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> commentService.listReplies(replyQuery(ROOT_ID, 1, 20)));

        assertEquals(CommentErrorCodeEnum.COMMENT_NOT_FOUND.getCode(), ex.getCode());
        verify(commentMapper, never()).selectReplyPage(any(), any());
        verifyNoInteractions(userQueryApi);
    }

    @Test
    void shouldReturnEmptyReplyPageWhenNoReplies() {
        when(commentMapper.selectLiveRootById(ROOT_ID)).thenReturn(root(ROOT_ID, VIDEO_ID, 1L, 0, false));
        Page<Comment> page = new Page<>(1, 20);
        page.setRecords(Collections.emptyList());
        page.setTotal(0);
        when(commentMapper.selectReplyPage(any(), eq(ROOT_ID))).thenReturn(page);

        PageVO<ReplyCommentVO> result = commentService.listReplies(replyQuery(ROOT_ID, null, null));

        assertTrue(result.getRecords().isEmpty());
        assertEquals(0L, result.getTotal());
        verifyNoInteractions(userQueryApi);
    }

    @Test
    void shouldReturnEmptyReplyPageWhenMapperReturnsNull() {
        when(commentMapper.selectLiveRootById(ROOT_ID)).thenReturn(root(ROOT_ID, VIDEO_ID, 1L, 0, false));
        when(commentMapper.selectReplyPage(any(), eq(ROOT_ID))).thenReturn(null);

        PageVO<ReplyCommentVO> result = commentService.listReplies(replyQuery(ROOT_ID, 1, 20));

        assertTrue(result.getRecords().isEmpty());
        assertEquals(0L, result.getTotal());
        verifyNoInteractions(userQueryApi);
    }

    @Test
    void shouldRejectNullRootIdWhenListingReplies() {
        BizException ex = assertThrows(BizException.class,
                () -> commentService.listReplies(replyQuery(null, 1, 20)));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verifyNoInteractions(commentMapper);
    }

    // ---------- helpers ----------

    private void stubRootForReply() {
        when(targetResolverProvider.getIfAvailable()).thenReturn(targetResolver);
    }

    private void stubReplyPreconditions() {
        when(commentMapper.selectRootForUpdate(ROOT_ID)).thenReturn(root(ROOT_ID, VIDEO_ID, 2L, 0, false));
        when(targetResolverProvider.getIfAvailable()).thenReturn(targetResolver);
        when(targetResolver.resolveCommentableOwnerId(VIDEO_ID)).thenReturn(2L);
    }

    private Comment root(Long id, Long videoId, Long userId, int replyCount, boolean deleted) {
        Comment comment = new Comment();
        comment.setId(id);
        comment.setVideoId(videoId);
        comment.setUserId(userId);
        comment.setContent("root-content");
        comment.setReplyCount((long) replyCount);
        comment.setDeleted(deleted);
        comment.setCreateTime(NOW);
        return comment;
    }

    private Comment reply(Long id, Long videoId, Long userId, Long rootId, Long replyToId,
                          Long replyToUserId, String content, boolean deleted) {
        Comment comment = new Comment();
        comment.setId(id);
        comment.setVideoId(videoId);
        comment.setUserId(userId);
        comment.setRootId(rootId);
        comment.setReplyToId(replyToId);
        comment.setReplyToUserId(replyToUserId);
        comment.setContent(content);
        comment.setReplyCount(0L);
        comment.setDeleted(deleted);
        comment.setCreateTime(NOW);
        return comment;
    }

    private UserBrief brief(Long uid, String nickname, String avatarUrl) {
        UserBrief brief = new UserBrief();
        brief.setUid(uid);
        brief.setNickname(nickname);
        brief.setAvatarUrl(avatarUrl);
        return brief;
    }

    private PublishCommentRequest publishRequest(Long videoId, String content) {
        PublishCommentRequest request = new PublishCommentRequest();
        request.setVideoId(videoId);
        request.setContent(content);
        return request;
    }

    private ReplyCommentRequest replyRequest(Long rootId, Long replyToId, String content) {
        ReplyCommentRequest request = new ReplyCommentRequest();
        request.setRootId(rootId);
        request.setReplyToId(replyToId);
        request.setContent(content);
        return request;
    }

    private RootCommentQuery rootQuery(Long videoId, Integer pageNum, Integer pageSize) {
        RootCommentQuery query = new RootCommentQuery();
        query.setVideoId(videoId);
        query.setPageNum(pageNum);
        query.setPageSize(pageSize);
        return query;
    }

    private ReplyCommentQuery replyQuery(Long rootId, Integer pageNum, Integer pageSize) {
        ReplyCommentQuery query = new ReplyCommentQuery();
        query.setRootId(rootId);
        query.setPageNum(pageNum);
        query.setPageSize(pageSize);
        return query;
    }
}
