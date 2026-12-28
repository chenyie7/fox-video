package com.chenyie7.fox.service.video.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCode;
import com.chenyie7.fox.framework.config.AvatarProperties;
import com.chenyie7.fox.framework.config.AvatarUrlResolver;
import com.chenyie7.fox.framework.query.PageVO;
import com.chenyie7.fox.framework.storage.StorageException;
import com.chenyie7.fox.framework.storage.StorageService;
import com.chenyie7.fox.service.user.api.UserApi;
import com.chenyie7.fox.service.user.api.UserBriefVO;
import com.chenyie7.fox.service.video.config.VideoProperties;
import com.chenyie7.fox.service.video.constant.VideoOperatorType;
import com.chenyie7.fox.service.video.constant.VideoReviewAction;
import com.chenyie7.fox.service.video.constant.VideoStatus;
import com.chenyie7.fox.service.video.dto.AdminVideoQuery;
import com.chenyie7.fox.service.video.entity.Video;
import com.chenyie7.fox.service.video.entity.VideoReviewLog;
import com.chenyie7.fox.service.video.entity.VideoTag;
import com.chenyie7.fox.service.video.exception.VideoErrorCode;
import com.chenyie7.fox.service.video.mapper.VideoMapper;
import com.chenyie7.fox.service.video.mapper.VideoReviewLogMapper;
import com.chenyie7.fox.service.video.mapper.VideoTagMapper;
import com.chenyie7.fox.service.video.vo.AdminVideoDetailVO;
import com.chenyie7.fox.service.video.vo.AdminVideoItemVO;
import com.chenyie7.fox.service.video.vo.PlayUrlVO;
import com.chenyie7.fox.service.video.vo.VideoReviewLogVO;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * {@link AdminVideoService} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@ExtendWith(MockitoExtension.class)
class AdminVideoServiceTest {

    private static final long ADMIN_ID = 900L;

    private static final long USER_ID = 100L;

    private static final long VIDEO_ID = 500L;

    private static final String AVATAR_BASE_URL = "https://cdn.example.com";

    private static final LocalDateTime SENTINEL = LocalDateTime.of(1970, 1, 1, 0, 0);

    @Mock
    private VideoMapper videoMapper;

    @Mock
    private VideoTagMapper videoTagMapper;

    @Mock
    private VideoReviewLogMapper reviewLogMapper;

    @Mock
    private CategoryService categoryService;

    @Mock
    private UserApi userApi;

    @Mock
    private StorageService storageService;

    private VideoProperties videoProperties;

    private AdminVideoService adminVideoService;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, Video.class);
        TableInfoHelper.initTableInfo(assistant, VideoTag.class);
        TableInfoHelper.initTableInfo(assistant, VideoReviewLog.class);
    }

    @BeforeEach
    void setUp() {
        videoProperties = new VideoProperties();
        AvatarProperties avatarProperties = new AvatarProperties();
        avatarProperties.setBaseUrl(AVATAR_BASE_URL + "/");
        avatarProperties.setDefaultPath("/static/avatar/default.png");
        adminVideoService = new AdminVideoService(videoMapper, videoTagMapper, reviewLogMapper,
                categoryService, userApi, storageService, new AvatarUrlResolver(avatarProperties),
                videoProperties);
    }

    @Test
    void shouldListVideosWithAuthorCategoryAndNormalizedTimes() {
        Page<Video> pageResult = new Page<>(2, 5);
        Video existing = video(USER_ID, VideoStatus.APPROVED, 4);
        LocalDateTime publishTime = LocalDateTime.of(2026, 12, 3, 8, 0);
        LocalDateTime reviewTime = LocalDateTime.of(2026, 12, 3, 7, 0);
        existing.setCoverPath("/VIDEO_COVER/a.png");
        existing.setCategoryId(5L);
        existing.setPublishTime(publishTime);
        existing.setReviewTime(reviewTime);
        existing.setReviewAdminId(ADMIN_ID);
        existing.setViewCount(12L);
        pageResult.setRecords(Collections.singletonList(existing));
        pageResult.setTotal(1);
        when(videoMapper.selectPage(any(), any())).thenReturn(pageResult);
        when(categoryService.getNameMapIncludingDeleted(any())).thenReturn(Map.of(5L, "已删除分类"));
        UserBriefVO user = new UserBriefVO();
        user.setUserId(USER_ID);
        user.setNickname("作者");
        when(userApi.getUserBriefList(any())).thenReturn(Collections.singletonList(user));
        AdminVideoQuery query = new AdminVideoQuery();
        query.setPageNum(2);
        query.setPageSize(5);
        query.setStatus(VideoStatus.APPROVED);
        query.setCategoryId(5L);
        query.setUserId(USER_ID);

        PageVO<AdminVideoItemVO> result = adminVideoService.list(query);

        assertEquals(2L, result.getPageNum());
        assertEquals(5L, result.getPageSize());
        assertEquals(1L, result.getTotal());
        AdminVideoItemVO item = result.getRecords().get(0);
        assertEquals(VIDEO_ID, item.getVideoId());
        assertEquals("标题", item.getTitle());
        assertEquals("https://cdn.example.com/VIDEO_COVER/a.png", item.getCoverUrl());
        assertEquals(USER_ID, item.getAuthor().getUserId());
        assertEquals("作者", item.getAuthor().getNickname());
        assertEquals(5L, item.getCategoryId());
        assertEquals("已删除分类", item.getCategoryName());
        assertEquals(VideoStatus.APPROVED, item.getStatus());
        assertEquals(12L, item.getViewCount());
        assertEquals(publishTime, item.getPublishTime());
        assertEquals(reviewTime, item.getReviewTime());
        assertEquals(ADMIN_ID, item.getReviewAdminId());
    }

    @Test
    void shouldListDefaultPageAndHideSentinelTimes() {
        Video existing = video(USER_ID, VideoStatus.DRAFT, 0);
        existing.setReviewTime(SENTINEL);
        existing.setPublishTime(SENTINEL);
        existing.setReviewAdminId(0L);
        Page<Video> pageResult = new Page<>(1, 20);
        pageResult.setRecords(Collections.singletonList(existing));
        when(videoMapper.selectPage(any(), any())).thenReturn(pageResult);
        when(userApi.getUserBriefList(any())).thenReturn(Collections.emptyList());

        PageVO<AdminVideoItemVO> result = adminVideoService.list(null);

        AdminVideoItemVO item = result.getRecords().get(0);
        assertEquals("用户已注销", item.getAuthor().getNickname());
        assertNull(item.getPublishTime());
        assertNull(item.getReviewTime());
        assertEquals("", item.getCategoryName());
    }

    @Test
    void shouldReturnEmptyPageWhenMapperReturnsNull() {
        when(videoMapper.selectPage(any(), any())).thenReturn(null);

        PageVO<AdminVideoItemVO> result = adminVideoService.list(new AdminVideoQuery());

        assertTrue(result.getRecords().isEmpty());
        assertEquals(0L, result.getTotal());
    }

    @Test
    void shouldReturnDetailWithTagsAndReviewLogs() {
        Video existing = video(USER_ID, VideoStatus.REJECTED, 3);
        existing.setCategoryId(5L);
        existing.setCoverPath("/VIDEO_COVER/a.png");
        existing.setRejectReason("不通过");
        existing.setReviewAdminId(ADMIN_ID);
        existing.setReviewTime(LocalDateTime.of(2026, 12, 3, 7, 0));
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(existing);
        when(videoTagMapper.selectList(any())).thenReturn(Arrays.asList(tag(1L, "a"), tag(2L, "b")));
        when(categoryService.getNameMapIncludingDeleted(any())).thenReturn(Map.of(5L, "动画"));
        UserBriefVO user = new UserBriefVO();
        user.setUserId(USER_ID);
        user.setNickname("作者");
        when(userApi.getUserBriefList(any())).thenReturn(Collections.singletonList(user));
        VideoReviewLog submitLog = log(1L, VideoReviewAction.SUBMIT, VideoOperatorType.USER, USER_ID, "",
                LocalDateTime.of(2026, 12, 1, 8, 0));
        VideoReviewLog rejectLog = log(2L, VideoReviewAction.REJECT, VideoOperatorType.ADMIN, ADMIN_ID, "不通过",
                LocalDateTime.of(2026, 12, 2, 8, 0));
        when(reviewLogMapper.selectList(any())).thenReturn(Arrays.asList(submitLog, rejectLog));

        AdminVideoDetailVO detail = adminVideoService.detail(VIDEO_ID);

        assertEquals(VIDEO_ID, detail.getVideoId());
        assertEquals("标题", detail.getTitle());
        assertEquals("简介", detail.getIntro());
        assertEquals("动画", detail.getCategoryName());
        assertEquals("https://cdn.example.com/VIDEO_COVER/a.png", detail.getCoverUrl());
        assertEquals(Arrays.asList("a", "b"), detail.getTags());
        assertEquals("作者", detail.getAuthor().getNickname());
        assertEquals(VideoStatus.REJECTED, detail.getStatus());
        assertEquals("不通过", detail.getRejectReason());
        assertEquals(3, detail.getVersion());
        assertEquals(2, detail.getReviewLogs().size());
        VideoReviewLogVO first = detail.getReviewLogs().get(0);
        assertEquals(1L, first.getId());
        assertEquals(VideoReviewAction.SUBMIT, first.getAction());
        assertEquals(VideoOperatorType.USER, first.getOperatorType());
        assertEquals(USER_ID, first.getOperatorId());
        assertEquals(LocalDateTime.of(2026, 12, 1, 8, 0), first.getCreateTime());
        assertEquals(VideoReviewAction.REJECT, detail.getReviewLogs().get(1).getAction());
        assertEquals("不通过", detail.getReviewLogs().get(1).getReason());
    }

    @Test
    void shouldReturnNotFoundWhenAdminDetailMissingOrDeleted() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> adminVideoService.detail(VIDEO_ID));

        assertEquals(VideoErrorCode.VIDEO_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(videoTagMapper, reviewLogMapper, userApi, categoryService);
    }

    @Test
    void shouldReturnDetailWithEmptyLogsWhenNoLogs() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(video(USER_ID, VideoStatus.DRAFT, 0));
        when(videoTagMapper.selectList(any())).thenReturn(null);
        when(reviewLogMapper.selectList(any())).thenReturn(null);
        when(userApi.getUserBriefList(any())).thenReturn(Collections.emptyList());

        AdminVideoDetailVO detail = adminVideoService.detail(VIDEO_ID);

        assertTrue(detail.getTags().isEmpty());
        assertTrue(detail.getReviewLogs().isEmpty());
        assertEquals("用户已注销", detail.getAuthor().getNickname());
        assertNull(detail.getReviewTime());
        assertNull(detail.getPublishTime());
    }

    @Test
    void shouldPresignAdminPlayUrlWithoutCountingViewOrWritingLog() {
        for (int status : new int[]{VideoStatus.DRAFT, VideoStatus.PENDING_REVIEW, VideoStatus.APPROVED,
                VideoStatus.REJECTED, VideoStatus.TAKEN_DOWN}) {
            Video existing = video(USER_ID, status, 1);
            existing.setSourcePath("/VIDEO_SOURCE/2026/12/a.mp4");
            when(videoMapper.selectById(VIDEO_ID)).thenReturn(existing);
            when(storageService.presignGetUrl("VIDEO_SOURCE/2026/12/a.mp4", Duration.ofHours(2)))
                    .thenReturn("https://storage/play");

            PlayUrlVO vo = adminVideoService.getPlayUrl(VIDEO_ID);

            assertEquals("https://storage/play", vo.getPlayUrl());
            assertEquals(Duration.ofHours(2).getSeconds(), vo.getExpiresInSeconds());
            org.mockito.Mockito.clearInvocations(storageService);
        }
        verify(videoMapper, never()).incrementViewCount(anyLong());
        verifyNoInteractions(reviewLogMapper);
    }

    @Test
    void shouldRejectAdminPlayUrlWhenVideoMissing() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> adminVideoService.getPlayUrl(VIDEO_ID));

        assertEquals(VideoErrorCode.VIDEO_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(storageService);
    }

    @Test
    void shouldRejectAdminPlayUrlWhenSourceMissing() {
        Video existing = video(USER_ID, VideoStatus.DRAFT, 1);
        existing.setSourcePath("");
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(existing);

        BizException ex = assertThrows(BizException.class, () -> adminVideoService.getPlayUrl(VIDEO_ID));

        assertEquals(VideoErrorCode.VIDEO_SOURCE_REQUIRED.getCode(), ex.getCode());
        verifyNoInteractions(storageService);
    }

    @Test
    void shouldTranslateStorageFailureForAdminPlayUrl() {
        Video existing = video(USER_ID, VideoStatus.APPROVED, 1);
        existing.setSourcePath("/VIDEO_SOURCE/a.mp4");
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(existing);
        when(storageService.presignGetUrl(anyString(), any())).thenThrow(new StorageException("down", null));

        BizException ex = assertThrows(BizException.class, () -> adminVideoService.getPlayUrl(VIDEO_ID));

        assertEquals(VideoErrorCode.VIDEO_STORAGE_ERROR.getCode(), ex.getCode());
    }

    @Test
    void shouldApprovePendingVideoAndWriteApproveLog() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(video(USER_ID, VideoStatus.PENDING_REVIEW, 3));
        when(videoMapper.updateForReview(anyLong(), anyInt(), anyInt(), anyInt(), anyLong(), any(), anyString(),
                any())).thenReturn(1);

        adminVideoService.approve(ADMIN_ID, VIDEO_ID, 3);

        ArgumentCaptor<LocalDateTime> reviewTimeCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        ArgumentCaptor<LocalDateTime> publishTimeCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(videoMapper).updateForReview(eq(VIDEO_ID), eq(3), eq(VideoStatus.PENDING_REVIEW),
                eq(VideoStatus.APPROVED), eq(ADMIN_ID), reviewTimeCaptor.capture(), eq(""),
                publishTimeCaptor.capture());
        assertNotNull(reviewTimeCaptor.getValue());
        assertNotNull(publishTimeCaptor.getValue());
        assertEquals(reviewTimeCaptor.getValue(), publishTimeCaptor.getValue());
        ArgumentCaptor<VideoReviewLog> logCaptor = ArgumentCaptor.forClass(VideoReviewLog.class);
        verify(reviewLogMapper).insert(logCaptor.capture());
        assertEquals(VideoReviewAction.APPROVE, logCaptor.getValue().getAction());
        assertEquals(VideoOperatorType.ADMIN, logCaptor.getValue().getOperatorType());
        assertEquals(ADMIN_ID, logCaptor.getValue().getOperatorId());
        assertEquals("", logCaptor.getValue().getReason());
    }

    @Test
    void shouldRejectPendingVideoWithTrimmedReasonAndKeepPublishTime() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(video(USER_ID, VideoStatus.PENDING_REVIEW, 3));
        when(videoMapper.updateForReview(anyLong(), anyInt(), anyInt(), anyInt(), anyLong(), any(), anyString(),
                any())).thenReturn(1);

        adminVideoService.reject(ADMIN_ID, VIDEO_ID, 3, "  内容不符合规范  ");

        verify(videoMapper).updateForReview(eq(VIDEO_ID), eq(3), eq(VideoStatus.PENDING_REVIEW),
                eq(VideoStatus.REJECTED), eq(ADMIN_ID), any(LocalDateTime.class),
                eq("内容不符合规范"), eq(null));
        ArgumentCaptor<VideoReviewLog> logCaptor = ArgumentCaptor.forClass(VideoReviewLog.class);
        verify(reviewLogMapper).insert(logCaptor.capture());
        assertEquals(VideoReviewAction.REJECT, logCaptor.getValue().getAction());
        assertEquals(VideoOperatorType.ADMIN, logCaptor.getValue().getOperatorType());
        assertEquals(ADMIN_ID, logCaptor.getValue().getOperatorId());
        assertEquals("内容不符合规范", logCaptor.getValue().getReason());
    }

    @Test
    void shouldRejectRejectWhenReasonBlankOrTooLong() {
        BizException nullEx = assertThrows(BizException.class,
                () -> adminVideoService.reject(ADMIN_ID, VIDEO_ID, 1, null));
        BizException blankEx = assertThrows(BizException.class,
                () -> adminVideoService.reject(ADMIN_ID, VIDEO_ID, 1, "   "));
        BizException longEx = assertThrows(BizException.class,
                () -> adminVideoService.reject(ADMIN_ID, VIDEO_ID, 1, "a".repeat(501)));

        assertEquals(VideoErrorCode.VIDEO_REJECT_REASON_REQUIRED.getCode(), nullEx.getCode());
        assertEquals(VideoErrorCode.VIDEO_REJECT_REASON_REQUIRED.getCode(), blankEx.getCode());
        assertEquals(CommonErrorCode.BAD_REQUEST.getCode(), longEx.getCode());
        verifyNoInteractions(videoMapper, reviewLogMapper);
    }

    @Test
    void shouldTakedownApprovedVideoWithReasonAndKeepPublishTime() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(video(USER_ID, VideoStatus.APPROVED, 4));
        when(videoMapper.updateForReview(anyLong(), anyInt(), anyInt(), anyInt(), anyLong(), any(), anyString(),
                any())).thenReturn(1);

        adminVideoService.takedown(ADMIN_ID, VIDEO_ID, 4, "  违规  ");

        verify(videoMapper).updateForReview(eq(VIDEO_ID), eq(4), eq(VideoStatus.APPROVED),
                eq(VideoStatus.TAKEN_DOWN), eq(ADMIN_ID), any(LocalDateTime.class), eq("违规"), eq(null));
        ArgumentCaptor<VideoReviewLog> logCaptor = ArgumentCaptor.forClass(VideoReviewLog.class);
        verify(reviewLogMapper).insert(logCaptor.capture());
        assertEquals(VideoReviewAction.TAKEDOWN, logCaptor.getValue().getAction());
        assertEquals("违规", logCaptor.getValue().getReason());
    }

    @Test
    void shouldRejectTakedownWhenReasonBlank() {
        BizException blankEx = assertThrows(BizException.class,
                () -> adminVideoService.takedown(ADMIN_ID, VIDEO_ID, 1, " "));
        BizException nullEx = assertThrows(BizException.class,
                () -> adminVideoService.takedown(ADMIN_ID, VIDEO_ID, 1, null));

        assertEquals(VideoErrorCode.VIDEO_TAKEDOWN_REASON_REQUIRED.getCode(), blankEx.getCode());
        assertEquals(VideoErrorCode.VIDEO_TAKEDOWN_REASON_REQUIRED.getCode(), nullEx.getCode());
        verifyNoInteractions(videoMapper, reviewLogMapper);
    }

    @Test
    void shouldRelistTakenDownVideoClearingReasonAndKeepingPublishTime() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(video(USER_ID, VideoStatus.TAKEN_DOWN, 5));
        when(videoMapper.updateForReview(anyLong(), anyInt(), anyInt(), anyInt(), anyLong(), any(), anyString(),
                any())).thenReturn(1);

        adminVideoService.relist(ADMIN_ID, VIDEO_ID, 5);

        verify(videoMapper).updateForReview(eq(VIDEO_ID), eq(5), eq(VideoStatus.TAKEN_DOWN),
                eq(VideoStatus.APPROVED), eq(ADMIN_ID), any(LocalDateTime.class), eq(""), eq(null));
        ArgumentCaptor<VideoReviewLog> logCaptor = ArgumentCaptor.forClass(VideoReviewLog.class);
        verify(reviewLogMapper).insert(logCaptor.capture());
        assertEquals(VideoReviewAction.RELIST, logCaptor.getValue().getAction());
        assertEquals(VideoOperatorType.ADMIN, logCaptor.getValue().getOperatorType());
        assertEquals("", logCaptor.getValue().getReason());
    }

    @Test
    void shouldReturnVersionConflictWhenConditionalUpdateAffectsNoRow() {
        Video existing = video(USER_ID, VideoStatus.PENDING_REVIEW, 1);
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(existing);
        when(videoMapper.updateForReview(anyLong(), anyInt(), anyInt(), anyInt(), anyLong(), any(), anyString(),
                any())).thenReturn(0);

        BizException ex = assertThrows(BizException.class, () -> adminVideoService.approve(ADMIN_ID, VIDEO_ID, 1));

        assertEquals(VideoErrorCode.VIDEO_VERSION_CONFLICT.getCode(), ex.getCode());
        assertEquals("稿件状态已变化，请刷新重试", ex.getMessage());
        verifyNoInteractions(reviewLogMapper);
    }

    @Test
    void shouldReturnNotFoundWhenVideoDisappearsDuringReviewUpdate() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(video(USER_ID, VideoStatus.PENDING_REVIEW, 1))
                .thenReturn(null);
        when(videoMapper.updateForReview(anyLong(), anyInt(), anyInt(), anyInt(), anyLong(), any(), anyString(),
                any())).thenReturn(0);

        BizException ex = assertThrows(BizException.class, () -> adminVideoService.approve(ADMIN_ID, VIDEO_ID, 1));

        assertEquals(VideoErrorCode.VIDEO_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(reviewLogMapper);
    }

    @Test
    void shouldReturnNotFoundWhenReviewingMissingVideo() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> adminVideoService.approve(ADMIN_ID, VIDEO_ID, 1));

        assertEquals(VideoErrorCode.VIDEO_NOT_FOUND.getCode(), ex.getCode());
        verify(videoMapper, never()).updateForReview(anyLong(), anyInt(), anyInt(), anyInt(), anyLong(), any(),
                anyString(), any());
        verifyNoInteractions(reviewLogMapper);
    }

    @Test
    void shouldRejectReviewWhenVersionMissing() {
        BizException ex = assertThrows(BizException.class, () -> adminVideoService.approve(ADMIN_ID, VIDEO_ID, null));

        assertEquals(CommonErrorCode.BAD_REQUEST.getCode(), ex.getCode());
        verifyNoInteractions(videoMapper, reviewLogMapper);
    }

    @Test
    void shouldWriteOnlyOneLogWhenTwoReviewersSubmitSameVersionConcurrently() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(video(USER_ID, VideoStatus.PENDING_REVIEW, 1));
        when(videoMapper.updateForReview(anyLong(), anyInt(), anyInt(), anyInt(), anyLong(), any(), anyString(),
                any())).thenReturn(1).thenReturn(0);

        adminVideoService.approve(ADMIN_ID, VIDEO_ID, 1);

        BizException ex = assertThrows(BizException.class, () -> adminVideoService.approve(ADMIN_ID + 1, VIDEO_ID, 1));

        assertEquals(VideoErrorCode.VIDEO_VERSION_CONFLICT.getCode(), ex.getCode());
        verify(reviewLogMapper, times(1)).insert(any(VideoReviewLog.class));
    }

    private Video video(Long userId, int status, int version) {
        Video video = new Video();
        video.setId(VIDEO_ID);
        video.setUserId(userId);
        video.setTitle("标题");
        video.setIntro("简介");
        video.setCoverPath("/cover.png");
        video.setSourcePath("/source.mp4");
        video.setCategoryId(0L);
        video.setStatus(status);
        video.setReviewAdminId(0L);
        video.setReviewTime(SENTINEL);
        video.setRejectReason("");
        video.setViewCount(0L);
        video.setPublishTime(SENTINEL);
        video.setVersion(version);
        return video;
    }

    private VideoTag tag(Long id, String name) {
        VideoTag tag = new VideoTag();
        tag.setId(id);
        tag.setVideoId(VIDEO_ID);
        tag.setTagName(name);
        return tag;
    }

    private VideoReviewLog log(Long id, int action, int operatorType, Long operatorId, String reason,
                               LocalDateTime createTime) {
        VideoReviewLog log = new VideoReviewLog();
        log.setId(id);
        log.setVideoId(VIDEO_ID);
        log.setAction(action);
        log.setOperatorType(operatorType);
        log.setOperatorId(operatorId);
        log.setReason(reason);
        log.setCreateTime(createTime);
        return log;
    }
}
