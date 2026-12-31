package com.chenyie7.fox.service.video.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCodeEnum;
import com.chenyie7.fox.framework.config.AvatarProperties;
import com.chenyie7.fox.framework.config.AvatarUrlResolver;
import com.chenyie7.fox.framework.query.PageVO;
import com.chenyie7.fox.framework.storage.StorageException;
import com.chenyie7.fox.framework.storage.StorageService;
import com.chenyie7.fox.service.config.api.SystemConfigApi;
import com.chenyie7.fox.service.config.enums.SystemConfigKeyEnum;
import com.chenyie7.fox.service.file.api.CompletedFileVO;
import com.chenyie7.fox.service.file.api.FileApi;
import com.chenyie7.fox.service.file.exception.FileErrorCodeEnum;
import com.chenyie7.fox.service.user.api.UserApi;
import com.chenyie7.fox.service.user.api.UserBriefVO;
import com.chenyie7.fox.service.video.config.VideoProperties;
import com.chenyie7.fox.service.video.constant.VideoReviewAction;
import com.chenyie7.fox.service.video.constant.VideoStatus;
import com.chenyie7.fox.service.video.dto.MyVideoQuery;
import com.chenyie7.fox.service.video.dto.UserVideoQuery;
import com.chenyie7.fox.service.video.dto.VideoCreateRequest;
import com.chenyie7.fox.service.video.dto.VideoUpdateRequest;
import com.chenyie7.fox.service.video.entity.Video;
import com.chenyie7.fox.service.video.entity.VideoReviewLog;
import com.chenyie7.fox.service.video.entity.VideoTag;
import com.chenyie7.fox.service.video.exception.VideoErrorCodeEnum;
import com.chenyie7.fox.service.video.mapper.VideoMapper;
import com.chenyie7.fox.service.video.mapper.VideoReviewLogMapper;
import com.chenyie7.fox.service.video.mapper.VideoTagMapper;
import com.chenyie7.fox.service.video.vo.MyVideoDetailVO;
import com.chenyie7.fox.service.video.vo.MyVideoItemVO;
import com.chenyie7.fox.service.video.vo.PlayUrlVO;
import com.chenyie7.fox.service.video.vo.VideoCardVO;
import com.chenyie7.fox.service.video.vo.VideoCreateVO;
import com.chenyie7.fox.service.video.vo.VideoDetailVO;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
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
 * {@link VideoService} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@ExtendWith(MockitoExtension.class)
class VideoServiceTest {

    private static final long USER_ID = 100L;

    private static final long OTHER_USER_ID = 200L;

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
    private FileApi fileApi;

    @Mock
    private UserApi userApi;

    @Mock
    private StorageService storageService;

    @Mock
    private SystemConfigApi systemConfigApi;

    private VideoProperties videoProperties;

    private VideoService videoService;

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
        AvatarUrlResolver avatarUrlResolver = new AvatarUrlResolver(avatarProperties);
        VideoViewSupport videoViewSupport = new VideoViewSupport(videoMapper, categoryService, userApi,
                storageService, avatarUrlResolver, videoProperties);
        lenient().when(systemConfigApi.getInt(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT)).thenReturn(5);
        lenient().when(systemConfigApi.getInt(SystemConfigKeyEnum.VIDEO_TAG_MAX_LENGTH)).thenReturn(20);
        videoService = new VideoService(videoMapper, videoTagMapper, reviewLogMapper, categoryService,
                fileApi, avatarUrlResolver, videoViewSupport, systemConfigApi);
    }

    // ---------- create ----------

    @Test
    void shouldCreateEmptyDraftWithDefaultFields() {
        doAnswer(invocation -> {
            Video video = invocation.getArgument(0);
            video.setId(VIDEO_ID);
            return 1;
        }).when(videoMapper).insert(any(Video.class));

        VideoCreateVO result = videoService.create(USER_ID, new VideoCreateRequest());

        assertEquals(VIDEO_ID, result.getVideoId());
        ArgumentCaptor<Video> captor = ArgumentCaptor.forClass(Video.class);
        verify(videoMapper).insert(captor.capture());
        Video saved = captor.getValue();
        assertEquals(USER_ID, saved.getUserId());
        assertEquals("", saved.getTitle());
        assertEquals("", saved.getIntro());
        assertEquals("", saved.getCoverPath());
        assertEquals("", saved.getSourcePath());
        assertEquals(0L, saved.getCategoryId());
        assertEquals(VideoStatus.DRAFT, saved.getStatus());
        assertEquals("", saved.getRejectReason());
        assertEquals(0L, saved.getViewCount());
        assertEquals(0, saved.getVersion());
        assertEquals(SENTINEL, saved.getPublishTime());
        assertEquals(SENTINEL, saved.getReviewTime());
        verifyNoInteractions(fileApi, categoryService, videoTagMapper);
    }

    @Test
    void shouldCreateDraftWithResolvedFilesCategoryAndNormalizedTags() {
        mockCompletedFile("cover-no", "VIDEO_COVER", "VIDEO_COVER/2026/12/cover.png");
        mockCompletedFile("source-no", "VIDEO_SOURCE", "VIDEO_SOURCE/2026/12/source.mp4");
        when(categoryService.requireActive(5L)).thenReturn(null);
        doAnswer(invocation -> {
            Video video = invocation.getArgument(0);
            video.setId(VIDEO_ID);
            return 1;
        }).when(videoMapper).insert(any(Video.class));
        VideoCreateRequest request = new VideoCreateRequest();
        request.setTitle("标题");
        request.setIntro("简介");
        request.setCategoryId(5L);
        request.setCoverFileNo("cover-no");
        request.setSourceFileNo("source-no");
        request.setTags(Arrays.asList(" a ", "a", "  ", "b"));

        videoService.create(USER_ID, request);

        ArgumentCaptor<Video> videoCaptor = ArgumentCaptor.forClass(Video.class);
        verify(videoMapper).insert(videoCaptor.capture());
        Video saved = videoCaptor.getValue();
        assertEquals("/VIDEO_COVER/2026/12/cover.png", saved.getCoverPath());
        assertEquals("/VIDEO_SOURCE/2026/12/source.mp4", saved.getSourcePath());
        assertEquals(5L, saved.getCategoryId());
        assertEquals("标题", saved.getTitle());
        assertEquals("简介", saved.getIntro());
        ArgumentCaptor<VideoTag> tagCaptor = ArgumentCaptor.forClass(VideoTag.class);
        verify(videoTagMapper, org.mockito.Mockito.times(2)).insert(tagCaptor.capture());
        assertEquals("a", tagCaptor.getAllValues().get(0).getTagName());
        assertEquals("b", tagCaptor.getAllValues().get(1).getTagName());
        assertEquals(VIDEO_ID, tagCaptor.getAllValues().get(0).getVideoId());
    }

    @Test
    void shouldRejectCreateWhenFileNotOwnedOrWrongSceneOrNotCompleted() {
        when(fileApi.getCompletedFile(USER_ID, "bad", "VIDEO_COVER"))
                .thenThrow(new BizException(FileErrorCodeEnum.FILE_NOT_FOUND));
        VideoCreateRequest request = new VideoCreateRequest();
        request.setCoverFileNo("bad");

        BizException ex = assertThrows(BizException.class, () -> videoService.create(USER_ID, request));

        assertEquals(FileErrorCodeEnum.FILE_NOT_FOUND.getCode(), ex.getCode());
        verifyVideoNotInserted();
    }

    @Test
    void shouldRejectCreateWhenResolvedFilePathInvalid() {
        CompletedFileVO file = new CompletedFileVO();
        file.setStoragePath("../evil.mp4");
        when(fileApi.getCompletedFile(USER_ID, "source-no", "VIDEO_SOURCE")).thenReturn(file);
        VideoCreateRequest request = new VideoCreateRequest();
        request.setSourceFileNo("source-no");

        BizException ex = assertThrows(BizException.class, () -> videoService.create(USER_ID, request));

        assertEquals(VideoErrorCodeEnum.VIDEO_RESOURCE_PATH_INVALID.getCode(), ex.getCode());
        verifyVideoNotInserted();
    }

    @Test
    void shouldRejectCreateWhenCategoryInvalid() {
        when(categoryService.requireActive(9L)).thenThrow(new BizException(VideoErrorCodeEnum.CATEGORY_NOT_FOUND));
        VideoCreateRequest request = new VideoCreateRequest();
        request.setCategoryId(9L);

        BizException ex = assertThrows(BizException.class, () -> videoService.create(USER_ID, request));

        assertEquals(VideoErrorCodeEnum.CATEGORY_NOT_FOUND.getCode(), ex.getCode());
        verifyVideoNotInserted();
    }

    @Test
    void shouldRejectCreateWhenTitleTooLong() {
        VideoCreateRequest request = new VideoCreateRequest();
        request.setTitle("a".repeat(101));

        BizException ex = assertThrows(BizException.class, () -> videoService.create(USER_ID, request));

        assertEquals(VideoErrorCodeEnum.VIDEO_TITLE_TOO_LONG.getCode(), ex.getCode());
        verifyVideoNotInserted();
    }

    @Test
    void shouldRejectCreateWhenIntroTooLong() {
        VideoCreateRequest request = new VideoCreateRequest();
        request.setIntro("a".repeat(2001));

        BizException ex = assertThrows(BizException.class, () -> videoService.create(USER_ID, request));

        assertEquals(VideoErrorCodeEnum.VIDEO_INTRO_TOO_LONG.getCode(), ex.getCode());
        verifyVideoNotInserted();
    }

    @Test
    void shouldRejectCreateWhenTooManyTags() {
        VideoCreateRequest request = new VideoCreateRequest();
        request.setTags(Arrays.asList("1", "2", "3", "4", "5", "6"));

        BizException ex = assertThrows(BizException.class, () -> videoService.create(USER_ID, request));

        assertEquals(VideoErrorCodeEnum.VIDEO_TAG_COUNT_EXCEEDED.getCode(), ex.getCode());
        verifyVideoNotInserted();
    }

    @Test
    void shouldRejectCreateWhenTagsExceedConfiguredMaxCount() {
        when(systemConfigApi.getInt(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT)).thenReturn(1);
        VideoCreateRequest request = new VideoCreateRequest();
        request.setTags(Arrays.asList("a", "b"));

        BizException ex = assertThrows(BizException.class, () -> videoService.create(USER_ID, request));

        assertEquals(VideoErrorCodeEnum.VIDEO_TAG_COUNT_EXCEEDED.getCode(), ex.getCode());
        verifyVideoNotInserted();
    }

    @Test
    void shouldRejectCreateWhenTagExceedsConfiguredMaxLength() {
        when(systemConfigApi.getInt(SystemConfigKeyEnum.VIDEO_TAG_MAX_LENGTH)).thenReturn(3);
        VideoCreateRequest request = new VideoCreateRequest();
        request.setTags(Collections.singletonList("abcd"));

        BizException ex = assertThrows(BizException.class, () -> videoService.create(USER_ID, request));

        assertEquals(VideoErrorCodeEnum.VIDEO_TAG_INVALID.getCode(), ex.getCode());
        verifyVideoNotInserted();
    }

    // ---------- update ----------

    @Test
    void shouldUpdateDraftKeepingStatusAndNotTouchingTagsWhenNull() {
        Video existing = video(USER_ID, VideoStatus.DRAFT, 2);
        existing.setCoverPath("");
        existing.setSourcePath("");
        when(videoMapper.selectOne(any())).thenReturn(existing);
        when(videoMapper.updateForUserEdit(anyLong(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyInt(), anyString(), anyString(), any(), anyString(), anyString(),
                org.mockito.ArgumentMatchers.anyInt(), anyString(), any())).thenReturn(1);
        VideoUpdateRequest request = updateRequest(VIDEO_ID, "新标题", "新简介", 0L);

        videoService.update(USER_ID, request);

        ArgumentCaptor<String> titleCaptor = ArgumentCaptor.forClass(String.class);
        verify(videoMapper).updateForUserEdit(eq(VIDEO_ID), eq(2), eq(VideoStatus.DRAFT),
                titleCaptor.capture(), eq("新简介"), eq(0L), eq(""), eq(""), eq(VideoStatus.DRAFT),
                eq(""), any(LocalDateTime.class));
        assertEquals("新标题", titleCaptor.getValue());
        verifyNoInteractions(videoTagMapper, reviewLogMapper, fileApi);
    }

    @Test
    void shouldUpdatePendingAndRejectedWithoutChangingStatus() {
        for (int status : new int[]{VideoStatus.PENDING_REVIEW, VideoStatus.REJECTED}) {
            Video existing = video(USER_ID, status, 1);
            existing.setCoverPath("");
            existing.setSourcePath("");
            existing.setRejectReason("旧原因");
            when(videoMapper.selectOne(any())).thenReturn(existing);
            when(videoMapper.updateForUserEdit(anyLong(), org.mockito.ArgumentMatchers.anyInt(),
                    org.mockito.ArgumentMatchers.anyInt(), anyString(), anyString(), any(), anyString(),
                    anyString(), org.mockito.ArgumentMatchers.anyInt(), anyString(), any())).thenReturn(1);
            VideoUpdateRequest request = updateRequest(VIDEO_ID, "标题", "简介", 3L);
            when(categoryService.requireActive(3L)).thenReturn(null);

            videoService.update(USER_ID, request);

            verify(videoMapper).updateForUserEdit(eq(VIDEO_ID), eq(1), eq(status), eq("标题"), eq("简介"),
                    eq(3L), eq(""), eq(""), eq(status), eq("旧原因"), any(LocalDateTime.class));
            org.mockito.Mockito.clearInvocations(videoMapper);
        }
    }

    @Test
    void shouldRejectUpdateTakenDownVideo() {
        when(videoMapper.selectOne(any())).thenReturn(video(USER_ID, VideoStatus.TAKEN_DOWN, 1));
        VideoUpdateRequest request = updateRequest(VIDEO_ID, "标题", "简介", 0L);

        BizException ex = assertThrows(BizException.class, () -> videoService.update(USER_ID, request));

        assertEquals(VideoErrorCodeEnum.VIDEO_STATUS_INVALID.getCode(), ex.getCode());
        verify(videoMapper, never()).updateForUserEdit(anyLong(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyInt(), anyString(), anyString(), any(), anyString(), anyString(),
                org.mockito.ArgumentMatchers.anyInt(), anyString(), any());
    }

    @Test
    void shouldTreatOtherUserOrDeletedVideoAsNotFoundOnUpdate() {
        when(videoMapper.selectOne(any())).thenReturn(null);
        VideoUpdateRequest request = updateRequest(VIDEO_ID, "标题", "简介", 0L);

        BizException ex = assertThrows(BizException.class, () -> videoService.update(OTHER_USER_ID, request));

        assertEquals(VideoErrorCodeEnum.VIDEO_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(fileApi, categoryService);
    }

    @Test
    void shouldUpdateApprovedMetadataKeepingApprovedAndNotWritingLog() {
        Video existing = video(USER_ID, VideoStatus.APPROVED, 4);
        existing.setCoverPath("/old/cover.png");
        existing.setSourcePath("/old/source.mp4");
        LocalDateTime originalPublishTime = LocalDateTime.of(2026, 12, 1, 10, 0);
        existing.setPublishTime(originalPublishTime);
        when(videoMapper.selectOne(any())).thenReturn(existing);
        when(categoryService.requireActive(6L)).thenReturn(null);
        mockCompletedFile("cover-no", "VIDEO_COVER", "VIDEO_COVER/2026/12/new.png");
        when(videoMapper.updateForUserEdit(anyLong(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyInt(), anyString(), anyString(), any(), anyString(), anyString(),
                org.mockito.ArgumentMatchers.anyInt(), anyString(), any())).thenReturn(1);
        VideoUpdateRequest request = updateRequest(VIDEO_ID, "新标题", "新简介", 6L);
        request.setCoverFileNo("cover-no");
        request.setTags(Arrays.asList("a", "b"));

        videoService.update(USER_ID, request);

        verify(videoMapper).updateForUserEdit(eq(VIDEO_ID), eq(4), eq(VideoStatus.APPROVED), eq("新标题"),
                eq("新简介"), eq(6L), eq("/VIDEO_COVER/2026/12/new.png"), eq("/old/source.mp4"),
                eq(VideoStatus.APPROVED), eq(""), any(LocalDateTime.class));
        verifyNoInteractions(reviewLogMapper);
        ArgumentCaptor<VideoTag> tagCaptor = ArgumentCaptor.forClass(VideoTag.class);
        verify(videoTagMapper, org.mockito.Mockito.times(2)).insert(tagCaptor.capture());
        assertEquals(Arrays.asList("a", "b"), tagCaptor.getAllValues().stream().map(VideoTag::getTagName).toList());
    }

    @Test
    void shouldMoveApprovedVideoToPendingWhenSourceChangedAndWriteSubmitLog() {
        Video existing = video(USER_ID, VideoStatus.APPROVED, 5);
        existing.setCoverPath("");
        existing.setSourcePath("/old/source.mp4");
        existing.setRejectReason("should clear");
        when(videoMapper.selectOne(any())).thenReturn(existing);
        mockCompletedFile("source-no", "VIDEO_SOURCE", "VIDEO_SOURCE/2026/12/new.mp4");
        when(videoMapper.updateForUserEdit(anyLong(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyInt(), anyString(), anyString(), any(), anyString(), anyString(),
                org.mockito.ArgumentMatchers.anyInt(), anyString(), any())).thenReturn(1);
        VideoUpdateRequest request = updateRequest(VIDEO_ID, "标题", "简介", 0L);
        request.setSourceFileNo("source-no");

        videoService.update(USER_ID, request);

        verify(videoMapper).updateForUserEdit(eq(VIDEO_ID), eq(5), eq(VideoStatus.APPROVED), eq("标题"),
                eq("简介"), eq(0L), eq(""), eq("/VIDEO_SOURCE/2026/12/new.mp4"),
                eq(VideoStatus.PENDING_REVIEW), eq(""), any(LocalDateTime.class));
        ArgumentCaptor<VideoReviewLog> logCaptor = ArgumentCaptor.forClass(VideoReviewLog.class);
        verify(reviewLogMapper).insert(logCaptor.capture());
        assertEquals(VideoReviewAction.SUBMIT, logCaptor.getValue().getAction());
        assertEquals(1, logCaptor.getValue().getOperatorType());
        assertEquals(USER_ID, logCaptor.getValue().getOperatorId());
        assertEquals(VIDEO_ID, logCaptor.getValue().getVideoId());
        assertEquals("", logCaptor.getValue().getReason());
    }

    @Test
    void shouldKeepApprovedWhenSourceFileResolvesToSamePath() {
        Video existing = video(USER_ID, VideoStatus.APPROVED, 5);
        existing.setCoverPath("");
        existing.setSourcePath("/same/source.mp4");
        when(videoMapper.selectOne(any())).thenReturn(existing);
        mockCompletedFile("source-no", "VIDEO_SOURCE", "same/source.mp4");
        when(videoMapper.updateForUserEdit(anyLong(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyInt(), anyString(), anyString(), any(), anyString(), anyString(),
                org.mockito.ArgumentMatchers.anyInt(), anyString(), any())).thenReturn(1);
        VideoUpdateRequest request = updateRequest(VIDEO_ID, "标题", "简介", 0L);
        request.setSourceFileNo("source-no");

        videoService.update(USER_ID, request);

        verify(videoMapper).updateForUserEdit(eq(VIDEO_ID), eq(5), eq(VideoStatus.APPROVED), eq("标题"),
                eq("简介"), eq(0L), eq(""), eq("/same/source.mp4"), eq(VideoStatus.APPROVED), eq(""),
                any(LocalDateTime.class));
        verifyNoInteractions(reviewLogMapper, videoTagMapper);
    }

    @Test
    void shouldThrowConflictWhenConditionalUpdateAffectsNoRow() {
        Video existing = video(USER_ID, VideoStatus.APPROVED, 5);
        existing.setSourcePath("/old/source.mp4");
        when(videoMapper.selectOne(any())).thenReturn(existing);
        mockCompletedFile("source-no", "VIDEO_SOURCE", "VIDEO_SOURCE/new.mp4");
        when(videoMapper.updateForUserEdit(anyLong(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyInt(), anyString(), anyString(), any(), anyString(), anyString(),
                org.mockito.ArgumentMatchers.anyInt(), anyString(), any())).thenReturn(0);
        VideoUpdateRequest request = updateRequest(VIDEO_ID, "标题", "简介", 0L);
        request.setSourceFileNo("source-no");
        request.setTags(Collections.singletonList("tag"));

        BizException ex = assertThrows(BizException.class, () -> videoService.update(USER_ID, request));

        assertEquals(VideoErrorCodeEnum.VIDEO_VERSION_CONFLICT.getCode(), ex.getCode());
        assertEquals("稿件状态已变化，请刷新重试", ex.getMessage());
        verifyNoInteractions(videoTagMapper, reviewLogMapper);
    }

    @Test
    void shouldReplaceTagsWhenTagsProvidedAndClearWhenEmptyList() {
        Video existing = video(USER_ID, VideoStatus.DRAFT, 1);
        when(videoMapper.selectOne(any())).thenReturn(existing);
        when(videoMapper.updateForUserEdit(anyLong(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyInt(), anyString(), anyString(), any(), anyString(), anyString(),
                org.mockito.ArgumentMatchers.anyInt(), anyString(), any())).thenReturn(1);
        VideoUpdateRequest request = updateRequest(VIDEO_ID, "标题", "简介", 0L);
        request.setTags(Collections.emptyList());

        videoService.update(USER_ID, request);

        verify(videoTagMapper).delete(any());
        verify(videoTagMapper, never()).insert(any(VideoTag.class));
    }

    @Test
    void shouldRejectUpdateWhenTagsExceedConfiguredMaxCount() {
        Video existing = video(USER_ID, VideoStatus.DRAFT, 2);
        when(videoMapper.selectOne(any())).thenReturn(existing);
        when(systemConfigApi.getInt(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT)).thenReturn(1);
        VideoUpdateRequest request = updateRequest(VIDEO_ID, "新标题", "新简介", 0L);
        request.setTags(Arrays.asList("a", "b"));

        BizException ex = assertThrows(BizException.class, () -> videoService.update(USER_ID, request));

        assertEquals(VideoErrorCodeEnum.VIDEO_TAG_COUNT_EXCEEDED.getCode(), ex.getCode());
        verify(videoMapper, never()).updateForUserEdit(anyLong(), anyInt(), anyInt(), anyString(), anyString(),
                any(), anyString(), anyString(), anyInt(), anyString(), any());
        verifyNoInteractions(videoTagMapper);
    }

    @Test
    void shouldRejectUpdateWhenTagExceedsConfiguredMaxLength() {
        Video existing = video(USER_ID, VideoStatus.DRAFT, 2);
        when(videoMapper.selectOne(any())).thenReturn(existing);
        when(systemConfigApi.getInt(SystemConfigKeyEnum.VIDEO_TAG_MAX_LENGTH)).thenReturn(3);
        VideoUpdateRequest request = updateRequest(VIDEO_ID, "新标题", "新简介", 0L);
        request.setTags(Collections.singletonList("abcd"));

        BizException ex = assertThrows(BizException.class, () -> videoService.update(USER_ID, request));

        assertEquals(VideoErrorCodeEnum.VIDEO_TAG_INVALID.getCode(), ex.getCode());
        verifyNoInteractions(videoTagMapper);
    }

    @Test
    void shouldNotModifyTagsWhenTagsNotProvided() {
        Video existing = video(USER_ID, VideoStatus.DRAFT, 1);
        when(videoMapper.selectOne(any())).thenReturn(existing);
        when(videoMapper.updateForUserEdit(anyLong(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyInt(), anyString(), anyString(), any(), anyString(), anyString(),
                org.mockito.ArgumentMatchers.anyInt(), anyString(), any())).thenReturn(1);

        videoService.update(USER_ID, updateRequest(VIDEO_ID, "标题", "简介", 0L));

        verifyNoInteractions(videoTagMapper);
    }

    // ---------- submit ----------

    @Test
    void shouldSubmitDraftWhenAllRequirementsMet() {
        Video existing = readyVideo(USER_ID, VideoStatus.DRAFT, 2);
        when(videoMapper.selectOne(any())).thenReturn(existing);
        when(videoTagMapper.selectList(any())).thenReturn(Collections.emptyList());
        when(videoMapper.updateStatusTransition(eq(VIDEO_ID), eq(2), eq(VideoStatus.DRAFT),
                eq(VideoStatus.PENDING_REVIEW), eq(""), any(LocalDateTime.class))).thenReturn(1);

        videoService.submit(USER_ID, VIDEO_ID);

        verify(categoryService).requireActive(5L);
        verify(videoMapper).updateStatusTransition(eq(VIDEO_ID), eq(2), eq(VideoStatus.DRAFT),
                eq(VideoStatus.PENDING_REVIEW), eq(""), any(LocalDateTime.class));
        ArgumentCaptor<VideoReviewLog> logCaptor = ArgumentCaptor.forClass(VideoReviewLog.class);
        verify(reviewLogMapper).insert(logCaptor.capture());
        assertEquals(VideoReviewAction.SUBMIT, logCaptor.getValue().getAction());
        assertEquals(1, logCaptor.getValue().getOperatorType());
        assertEquals(USER_ID, logCaptor.getValue().getOperatorId());
    }

    @Test
    void shouldSubmitRejectedVideo() {
        Video existing = readyVideo(USER_ID, VideoStatus.REJECTED, 3);
        existing.setRejectReason("旧驳回原因");
        when(videoMapper.selectOne(any())).thenReturn(existing);
        when(videoTagMapper.selectList(any())).thenReturn(Collections.emptyList());
        when(videoMapper.updateStatusTransition(eq(VIDEO_ID), eq(3), eq(VideoStatus.REJECTED),
                eq(VideoStatus.PENDING_REVIEW), eq(""), any(LocalDateTime.class))).thenReturn(1);

        videoService.submit(USER_ID, VIDEO_ID);

        verify(videoMapper).updateStatusTransition(eq(VIDEO_ID), eq(3), eq(VideoStatus.REJECTED),
                eq(VideoStatus.PENDING_REVIEW), eq(""), any(LocalDateTime.class));
        verify(reviewLogMapper).insert(any(VideoReviewLog.class));
    }

    @Test
    void shouldRejectSubmitWhenTitleBlankOrTooLong() {
        Video blank = readyVideo(USER_ID, VideoStatus.DRAFT, 1);
        blank.setTitle("   ");
        when(videoMapper.selectOne(any())).thenReturn(blank);
        BizException blankEx = assertThrows(BizException.class, () -> videoService.submit(USER_ID, VIDEO_ID));
        assertEquals(VideoErrorCodeEnum.VIDEO_TITLE_REQUIRED.getCode(), blankEx.getCode());

        Video tooLong = readyVideo(USER_ID, VideoStatus.DRAFT, 1);
        tooLong.setTitle("a".repeat(101));
        when(videoMapper.selectOne(any())).thenReturn(tooLong);
        BizException longEx = assertThrows(BizException.class, () -> videoService.submit(USER_ID, VIDEO_ID));
        assertEquals(VideoErrorCodeEnum.VIDEO_TITLE_TOO_LONG.getCode(), longEx.getCode());
        verifyNoInteractions(reviewLogMapper);
    }

    @Test
    void shouldRejectSubmitWhenSourceCoverCategoryMissing() {
        Video noSource = readyVideo(USER_ID, VideoStatus.DRAFT, 1);
        noSource.setSourcePath("");
        when(videoMapper.selectOne(any())).thenReturn(noSource);
        assertEquals(VideoErrorCodeEnum.VIDEO_SOURCE_REQUIRED.getCode(),
                assertThrows(BizException.class, () -> videoService.submit(USER_ID, VIDEO_ID)).getCode());

        Video noCover = readyVideo(USER_ID, VideoStatus.DRAFT, 1);
        noCover.setCoverPath(" ");
        when(videoMapper.selectOne(any())).thenReturn(noCover);
        assertEquals(VideoErrorCodeEnum.VIDEO_COVER_REQUIRED.getCode(),
                assertThrows(BizException.class, () -> videoService.submit(USER_ID, VIDEO_ID)).getCode());

        Video noCategory = readyVideo(USER_ID, VideoStatus.DRAFT, 1);
        noCategory.setCategoryId(0L);
        when(videoMapper.selectOne(any())).thenReturn(noCategory);
        assertEquals(VideoErrorCodeEnum.VIDEO_CATEGORY_INVALID.getCode(),
                assertThrows(BizException.class, () -> videoService.submit(USER_ID, VIDEO_ID)).getCode());

        Video deletedCategory = readyVideo(USER_ID, VideoStatus.DRAFT, 1);
        when(videoMapper.selectOne(any())).thenReturn(deletedCategory);
        when(categoryService.requireActive(5L)).thenThrow(new BizException(VideoErrorCodeEnum.CATEGORY_NOT_FOUND));
        assertEquals(VideoErrorCodeEnum.CATEGORY_NOT_FOUND.getCode(),
                assertThrows(BizException.class, () -> videoService.submit(USER_ID, VIDEO_ID)).getCode());
        verify(videoMapper, never()).updateStatusTransition(anyLong(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyInt(), anyString(), any());
    }

    @Test
    void shouldRejectSubmitWhenStatusNotDraftOrRejected() {
        for (int status : new int[]{VideoStatus.PENDING_REVIEW, VideoStatus.APPROVED, VideoStatus.TAKEN_DOWN}) {
            when(videoMapper.selectOne(any())).thenReturn(readyVideo(USER_ID, status, 1));

            BizException ex = assertThrows(BizException.class, () -> videoService.submit(USER_ID, VIDEO_ID));

            assertEquals(VideoErrorCodeEnum.VIDEO_STATUS_INVALID.getCode(), ex.getCode());
        }
        verifyNoInteractions(reviewLogMapper);
    }

    @Test
    void shouldRejectSubmitWhenStoredTagsExceedConfiguredMaxCount() {
        when(videoMapper.selectOne(any())).thenReturn(readyVideo(USER_ID, VideoStatus.DRAFT, 1));
        when(videoTagMapper.selectList(any())).thenReturn(Arrays.asList(tag("a"), tag("b")));
        when(systemConfigApi.getInt(SystemConfigKeyEnum.VIDEO_TAG_MAX_COUNT)).thenReturn(1);

        BizException ex = assertThrows(BizException.class, () -> videoService.submit(USER_ID, VIDEO_ID));

        assertEquals(VideoErrorCodeEnum.VIDEO_TAG_COUNT_EXCEEDED.getCode(), ex.getCode());
        verifyNoInteractions(reviewLogMapper);
    }

    @Test
    void shouldThrowConflictWhenSubmitUpdateAffectsNoRow() {
        when(videoMapper.selectOne(any())).thenReturn(readyVideo(USER_ID, VideoStatus.DRAFT, 1));
        when(videoTagMapper.selectList(any())).thenReturn(Collections.emptyList());
        when(videoMapper.updateStatusTransition(anyLong(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyInt(), anyString(), any()))
                .thenReturn(0);

        BizException ex = assertThrows(BizException.class, () -> videoService.submit(USER_ID, VIDEO_ID));

        assertEquals(VideoErrorCodeEnum.VIDEO_VERSION_CONFLICT.getCode(), ex.getCode());
        verifyNoInteractions(reviewLogMapper);
    }

    // ---------- withdraw ----------

    @Test
    void shouldWithdrawPendingVideoAndWriteWithdrawLog() {
        Video existing = video(USER_ID, VideoStatus.PENDING_REVIEW, 2);
        when(videoMapper.selectOne(any())).thenReturn(existing);
        when(videoMapper.updateStatusTransition(anyLong(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyInt(), anyString(), any()))
                .thenReturn(1);

        videoService.withdraw(USER_ID, VIDEO_ID);

        verify(videoMapper).updateStatusTransition(eq(VIDEO_ID), eq(2), eq(VideoStatus.PENDING_REVIEW),
                eq(VideoStatus.DRAFT), eq(""), any(LocalDateTime.class));
        ArgumentCaptor<VideoReviewLog> logCaptor = ArgumentCaptor.forClass(VideoReviewLog.class);
        verify(reviewLogMapper).insert(logCaptor.capture());
        assertEquals(VideoReviewAction.WITHDRAW, logCaptor.getValue().getAction());
        assertEquals(1, logCaptor.getValue().getOperatorType());
        assertEquals(USER_ID, logCaptor.getValue().getOperatorId());
    }

    @Test
    void shouldRejectWithdrawWhenStatusNotPending() {
        for (int status : new int[]{VideoStatus.DRAFT, VideoStatus.APPROVED, VideoStatus.REJECTED,
                VideoStatus.TAKEN_DOWN}) {
            when(videoMapper.selectOne(any())).thenReturn(video(USER_ID, status, 1));

            BizException ex = assertThrows(BizException.class, () -> videoService.withdraw(USER_ID, VIDEO_ID));

            assertEquals(VideoErrorCodeEnum.VIDEO_STATUS_INVALID.getCode(), ex.getCode());
        }
        verify(videoMapper, never()).updateStatusTransition(anyLong(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyInt(), anyString(), any());
        verifyNoInteractions(reviewLogMapper);
    }

    // ---------- delete ----------

    @Test
    void shouldLogicallyDeleteVideoAndTagsWhenOwnerDeletes() {
        Video existing = video(USER_ID, VideoStatus.APPROVED, 1);
        when(videoMapper.selectOne(any())).thenReturn(existing);

        videoService.delete(USER_ID, VIDEO_ID);

        verify(videoMapper).deleteById(VIDEO_ID);
        verify(videoTagMapper).delete(any());
        verifyNoInteractions(reviewLogMapper);
    }

    @Test
    void shouldRejectDeleteWhenVideoNotOwnedOrDeleted() {
        when(videoMapper.selectOne(any())).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> videoService.delete(OTHER_USER_ID, VIDEO_ID));

        assertEquals(VideoErrorCodeEnum.VIDEO_NOT_FOUND.getCode(), ex.getCode());
        verify(videoMapper, never()).deleteById(anyLong());
        verifyNoInteractions(videoTagMapper);
    }

    // ---------- my detail / list ----------

    @Test
    void shouldReturnMyVideoDetailWithEmptyCoverAndNullPublishTimeWhenDraft() {
        Video existing = video(USER_ID, VideoStatus.DRAFT, 7);
        existing.setTitle("标题");
        existing.setIntro("简介");
        existing.setCategoryId(5L);
        existing.setCoverPath("");
        existing.setRejectReason("");
        existing.setPublishTime(SENTINEL);
        existing.setCreateTime(LocalDateTime.of(2026, 12, 1, 8, 0));
        existing.setUpdateTime(LocalDateTime.of(2026, 12, 2, 8, 0));
        when(videoMapper.selectOne(any())).thenReturn(existing);
        when(categoryService.getNameMapIncludingDeleted(Collections.singletonList(5L)))
                .thenReturn(Map.of(5L, "动画"));
        when(videoTagMapper.selectList(any())).thenReturn(Collections.singletonList(tag("a")));

        MyVideoDetailVO vo = videoService.getMyDetail(USER_ID, VIDEO_ID);

        assertEquals(VIDEO_ID, vo.getVideoId());
        assertEquals("标题", vo.getTitle());
        assertEquals("简介", vo.getIntro());
        assertEquals(5L, vo.getCategoryId());
        assertEquals("动画", vo.getCategoryName());
        assertEquals("", vo.getCoverUrl());
        assertEquals(Collections.singletonList("a"), vo.getTags());
        assertEquals(VideoStatus.DRAFT, vo.getStatus());
        assertEquals("", vo.getRejectReason());
        assertEquals(0L, vo.getViewCount());
        assertNull(vo.getPublishTime());
        assertEquals(7, vo.getVersion());
        assertEquals(LocalDateTime.of(2026, 12, 1, 8, 0), vo.getCreateTime());
    }

    @Test
    void shouldReturnMyVideoDetailWithResolvedCoverAndPublishTimeWhenPublished() {
        Video existing = video(USER_ID, VideoStatus.APPROVED, 1);
        existing.setCoverPath("/VIDEO_COVER/a.png");
        existing.setPublishTime(LocalDateTime.of(2026, 12, 3, 8, 0));
        existing.setViewCount(12L);
        when(videoMapper.selectOne(any())).thenReturn(existing);
        when(videoTagMapper.selectList(any())).thenReturn(Collections.emptyList());

        MyVideoDetailVO vo = videoService.getMyDetail(USER_ID, VIDEO_ID);

        assertEquals("https://cdn.example.com/VIDEO_COVER/a.png", vo.getCoverUrl());
        assertEquals(LocalDateTime.of(2026, 12, 3, 8, 0), vo.getPublishTime());
        assertEquals(12L, vo.getViewCount());
        assertEquals("", vo.getCategoryName());
    }

    @Test
    void shouldReturnMyDetailNotFoundForOtherUser() {
        when(videoMapper.selectOne(any())).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> videoService.getMyDetail(OTHER_USER_ID, VIDEO_ID));

        assertEquals(VideoErrorCodeEnum.VIDEO_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void shouldListMyVideosWithDefaultPagingAndMapFields() {
        Page<Video> pageResult = new Page<>(1, 20);
        Video existing = video(USER_ID, VideoStatus.REJECTED, 1);
        existing.setCoverPath("/VIDEO_COVER/a.png");
        existing.setPublishTime(SENTINEL);
        existing.setRejectReason("不通过");
        pageResult.setRecords(Collections.singletonList(existing));
        pageResult.setTotal(1);
        when(videoMapper.selectPage(any(), any())).thenReturn(pageResult);

        PageVO<MyVideoItemVO> result = videoService.listMy(USER_ID, null);

        assertEquals(1L, result.getTotal());
        assertEquals(1L, result.getPageNum());
        assertEquals(20L, result.getPageSize());
        assertEquals(1, result.getRecords().size());
        MyVideoItemVO item = result.getRecords().get(0);
        assertEquals(VIDEO_ID, item.getVideoId());
        assertEquals("https://cdn.example.com/VIDEO_COVER/a.png", item.getCoverUrl());
        assertEquals(VideoStatus.REJECTED, item.getStatus());
        assertNull(item.getPublishTime());
        assertEquals("不通过", item.getRejectReason());
    }

    @Test
    void shouldListMyVideosWithStatusFilterAndCustomPaging() {
        Page<Video> pageResult = new Page<>(2, 5);
        when(videoMapper.selectPage(any(), any())).thenReturn(pageResult);
        MyVideoQuery query = new MyVideoQuery();
        query.setPageNum(2);
        query.setPageSize(5);
        query.setStatus(VideoStatus.APPROVED);

        PageVO<MyVideoItemVO> result = videoService.listMy(USER_ID, query);

        assertEquals(2L, result.getPageNum());
        assertEquals(5L, result.getPageSize());
        assertTrue(result.getRecords().isEmpty());
        verify(videoMapper).selectPage(any(), any());
    }

    // ---------- public detail / user list ----------

    @Test
    void shouldReturnPublicDetailWithResolvedAuthorAvatarAndDeletedCategoryName() {
        Video existing = video(USER_ID, VideoStatus.APPROVED, 1);
        existing.setTitle("公开标题");
        existing.setIntro("公开简介");
        existing.setCategoryId(5L);
        existing.setCoverPath("/VIDEO_COVER/a.png");
        existing.setPublishTime(LocalDateTime.of(2026, 12, 3, 8, 0));
        existing.setViewCount(9L);
        when(videoMapper.selectOne(any())).thenReturn(existing);
        when(categoryService.getNameMapIncludingDeleted(Collections.singletonList(5L)))
                .thenReturn(Map.of(5L, "已删除分类"));
        when(videoTagMapper.selectList(any())).thenReturn(Arrays.asList(tag("a"), tag("b")));
        UserBriefVO user = new UserBriefVO();
        user.setUserId(USER_ID);
        user.setNickname("作者");
        user.setAvatarUrl("/avatar/a.png");
        when(userApi.getUserBriefList(any())).thenReturn(Collections.singletonList(user));

        VideoDetailVO vo = videoService.getPublicDetail(VIDEO_ID);

        assertEquals(VIDEO_ID, vo.getVideoId());
        assertEquals("公开标题", vo.getTitle());
        assertEquals("已删除分类", vo.getCategoryName());
        assertEquals("https://cdn.example.com/VIDEO_COVER/a.png", vo.getCoverUrl());
        assertEquals(Arrays.asList("a", "b"), vo.getTags());
        assertEquals(USER_ID, vo.getAuthor().getUserId());
        assertEquals("作者", vo.getAuthor().getNickname());
        assertEquals("https://cdn.example.com/avatar/a.png", vo.getAuthor().getAvatarUrl());
        assertEquals(9L, vo.getViewCount());
        assertEquals(LocalDateTime.of(2026, 12, 3, 8, 0), vo.getPublishTime());
    }

    @Test
    void shouldDegradeMissingAuthorInPublicDetail() {
        Video existing = video(USER_ID, VideoStatus.APPROVED, 1);
        when(videoMapper.selectOne(any())).thenReturn(existing);
        when(videoTagMapper.selectList(any())).thenReturn(Collections.emptyList());
        when(userApi.getUserBriefList(any())).thenReturn(Collections.emptyList());

        VideoDetailVO vo = videoService.getPublicDetail(VIDEO_ID);

        assertEquals(USER_ID, vo.getAuthor().getUserId());
        assertEquals("用户已注销", vo.getAuthor().getNickname());
        assertEquals("", vo.getAuthor().getAvatarUrl());
    }

    @Test
    void shouldReturnNotFoundForPublicDetailWhenVideoMissingOrNotApproved() {
        when(videoMapper.selectOne(any())).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> videoService.getPublicDetail(VIDEO_ID));

        assertEquals(VideoErrorCodeEnum.VIDEO_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(userApi, videoTagMapper);
    }

    @Test
    void shouldListUserApprovedVideosWithAuthorAndCategory() {
        Page<Video> pageResult = new Page<>(1, 20);
        Video existing = video(USER_ID, VideoStatus.APPROVED, 1);
        existing.setCategoryId(5L);
        existing.setCoverPath("/VIDEO_COVER/a.png");
        existing.setPublishTime(LocalDateTime.of(2026, 12, 3, 8, 0));
        pageResult.setRecords(Collections.singletonList(existing));
        pageResult.setTotal(1);
        when(videoMapper.selectPage(any(), any())).thenReturn(pageResult);
        when(categoryService.getNameMapIncludingDeleted(any())).thenReturn(Map.of(5L, "动画"));
        UserBriefVO user = new UserBriefVO();
        user.setUserId(USER_ID);
        user.setNickname("作者");
        user.setAvatarUrl("/avatar/a.png");
        when(userApi.getUserBriefList(any())).thenReturn(Collections.singletonList(user));
        UserVideoQuery query = new UserVideoQuery();
        query.setUserId(USER_ID);

        PageVO<VideoCardVO> result = videoService.listByUser(query);

        assertEquals(1L, result.getTotal());
        VideoCardVO card = result.getRecords().get(0);
        assertEquals(VIDEO_ID, card.getVideoId());
        assertEquals("动画", card.getCategoryName());
        assertEquals("https://cdn.example.com/avatar/a.png", card.getAuthor().getAvatarUrl());
    }

    @Test
    void shouldDegradeAuthorInUserListWhenUserNotFound() {
        Page<Video> pageResult = new Page<>(1, 20);
        Video existing = video(488L, VideoStatus.APPROVED, 1);
        pageResult.setRecords(Collections.singletonList(existing));
        pageResult.setTotal(1);
        when(videoMapper.selectPage(any(), any())).thenReturn(pageResult);
        when(userApi.getUserBriefList(any())).thenReturn(Collections.emptyList());
        UserVideoQuery query = new UserVideoQuery();
        query.setUserId(488L);

        PageVO<VideoCardVO> result = videoService.listByUser(query);

        assertEquals("用户已注销", result.getRecords().get(0).getAuthor().getNickname());
        assertEquals("", result.getRecords().get(0).getAuthor().getAvatarUrl());
    }

    @Test
    void shouldReturnEmptyUserListWhenNoVideos() {
        Page<Video> pageResult = new Page<>(1, 20);
        when(videoMapper.selectPage(any(), any())).thenReturn(pageResult);
        UserVideoQuery query = new UserVideoQuery();
        query.setUserId(999L);

        PageVO<VideoCardVO> result = videoService.listByUser(query);

        assertTrue(result.getRecords().isEmpty());
        assertEquals(0L, result.getTotal());
        verifyNoInteractions(userApi);
    }

    @Test
    void shouldRejectUserListWhenUserIdMissing() {
        BizException ex = assertThrows(BizException.class, () -> videoService.listByUser(new UserVideoQuery()));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
    }

    // ---------- play url ----------

    @Test
    void shouldPresignAndIncrementViewCountForAnonymousApprovedVideo() {
        Video existing = video(USER_ID, VideoStatus.APPROVED, 1);
        existing.setSourcePath("/VIDEO_SOURCE/2026/12/a.mp4");
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(existing);
        when(storageService.presignGetUrl("VIDEO_SOURCE/2026/12/a.mp4", Duration.ofHours(2)))
                .thenReturn("https://storage/play");

        PlayUrlVO vo = videoService.getPlayUrl(null, VIDEO_ID);

        assertEquals("https://storage/play", vo.getPlayUrl());
        assertEquals(Duration.ofHours(2).getSeconds(), vo.getExpiresInSeconds());
        verify(videoMapper).incrementViewCount(VIDEO_ID, VideoStatus.APPROVED);
    }

    @Test
    void shouldIncrementViewCountForNonAuthorLoggedInApprovedVideo() {
        Video existing = video(USER_ID, VideoStatus.APPROVED, 1);
        existing.setSourcePath("/VIDEO_SOURCE/a.mp4");
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(existing);
        when(storageService.presignGetUrl(anyString(), any())).thenReturn("url");

        videoService.getPlayUrl(OTHER_USER_ID, VIDEO_ID);

        verify(videoMapper).incrementViewCount(VIDEO_ID, VideoStatus.APPROVED);
    }

    @Test
    void shouldUseConfiguredExpireAndNotIncrementForAuthorPreview() {
        Video existing = video(USER_ID, VideoStatus.APPROVED, 1);
        existing.setSourcePath("/VIDEO_SOURCE/a.mp4");
        videoProperties.setPlayUrlExpire(Duration.ofMinutes(30));
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(existing);
        when(storageService.presignGetUrl("VIDEO_SOURCE/a.mp4", Duration.ofMinutes(30))).thenReturn("url");

        PlayUrlVO vo = videoService.getPlayUrl(USER_ID, VIDEO_ID);

        assertEquals(Duration.ofMinutes(30).getSeconds(), vo.getExpiresInSeconds());
        verify(videoMapper, never()).incrementViewCount(anyLong(), anyInt());
    }

    @Test
    void shouldAllowAuthorPreviewOfUnpublishedStatusesWithoutIncrement() {
        for (int status : new int[]{VideoStatus.DRAFT, VideoStatus.PENDING_REVIEW, VideoStatus.REJECTED,
                VideoStatus.TAKEN_DOWN}) {
            Video existing = video(USER_ID, status, 1);
            existing.setSourcePath("/VIDEO_SOURCE/a.mp4");
            when(videoMapper.selectById(VIDEO_ID)).thenReturn(existing);
            when(storageService.presignGetUrl(anyString(), any())).thenReturn("url");

            videoService.getPlayUrl(USER_ID, VIDEO_ID);

            verify(storageService).presignGetUrl(eq("VIDEO_SOURCE/a.mp4"), any());
            org.mockito.Mockito.clearInvocations(storageService);
        }
        verify(videoMapper, never()).incrementViewCount(anyLong(), anyInt());
    }

    @Test
    void shouldRejectPlayUrlForUnpublishedVideoByAnonymousOrOtherUser() {
        for (int status : new int[]{VideoStatus.DRAFT, VideoStatus.PENDING_REVIEW, VideoStatus.REJECTED,
                VideoStatus.TAKEN_DOWN}) {
            Video existing = video(USER_ID, status, 1);
            existing.setSourcePath("/VIDEO_SOURCE/a.mp4");
            when(videoMapper.selectById(VIDEO_ID)).thenReturn(existing);

            assertEquals(VideoErrorCodeEnum.VIDEO_NOT_FOUND.getCode(),
                    assertThrows(BizException.class, () -> videoService.getPlayUrl(null, VIDEO_ID)).getCode());
            assertEquals(VideoErrorCodeEnum.VIDEO_NOT_FOUND.getCode(),
                    assertThrows(BizException.class, () -> videoService.getPlayUrl(OTHER_USER_ID, VIDEO_ID)).getCode());
        }
        verify(videoMapper, never()).incrementViewCount(anyLong(), anyInt());
        verifyNoInteractions(storageService);
    }

    @Test
    void shouldRejectPlayUrlForDeletedOrMissingVideoForAnyIdentity() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(null);

        assertEquals(VideoErrorCodeEnum.VIDEO_NOT_FOUND.getCode(),
                assertThrows(BizException.class, () -> videoService.getPlayUrl(null, VIDEO_ID)).getCode());
        assertEquals(VideoErrorCodeEnum.VIDEO_NOT_FOUND.getCode(),
                assertThrows(BizException.class, () -> videoService.getPlayUrl(USER_ID, VIDEO_ID)).getCode());
        verifyNoInteractions(storageService);
    }

    @Test
    void shouldRejectPlayUrlWhenSourceMissing() {
        Video existing = video(USER_ID, VideoStatus.APPROVED, 1);
        existing.setSourcePath("");
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(existing);

        BizException ex = assertThrows(BizException.class, () -> videoService.getPlayUrl(USER_ID, VIDEO_ID));

        assertEquals(VideoErrorCodeEnum.VIDEO_SOURCE_REQUIRED.getCode(), ex.getCode());
        verifyNoInteractions(storageService);
    }

    @Test
    void shouldTranslateStorageFailureWhenPresigningPlayUrl() {
        Video existing = video(USER_ID, VideoStatus.APPROVED, 1);
        existing.setSourcePath("/VIDEO_SOURCE/a.mp4");
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(existing);
        when(storageService.presignGetUrl(anyString(), any())).thenThrow(new StorageException("down", null));

        BizException ex = assertThrows(BizException.class, () -> videoService.getPlayUrl(USER_ID, VIDEO_ID));

        assertEquals(VideoErrorCodeEnum.VIDEO_STORAGE_ERROR.getCode(), ex.getCode());
    }

    private void mockCompletedFile(String fileNo, String scene, String storagePath) {
        CompletedFileVO file = new CompletedFileVO();
        file.setFileNo(fileNo);
        file.setStoragePath(storagePath);
        file.setContentType("application/octet-stream");
        file.setFileSize(100L);
        when(fileApi.getCompletedFile(USER_ID, fileNo, scene)).thenReturn(file);
    }

    private void verifyVideoNotInserted() {
        verify(videoMapper, never()).insert(any(Video.class));
        verifyNoInteractions(videoTagMapper);
    }

    private VideoUpdateRequest updateRequest(Long videoId, String title, String intro, Long categoryId) {
        VideoUpdateRequest request = new VideoUpdateRequest();
        request.setVideoId(videoId);
        request.setTitle(title);
        request.setIntro(intro);
        request.setCategoryId(categoryId);
        return request;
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

    private Video readyVideo(Long userId, int status, int version) {
        Video video = video(userId, status, version);
        video.setCategoryId(5L);
        return video;
    }

    private VideoTag tag(String name) {
        VideoTag tag = new VideoTag();
        tag.setId((long) name.hashCode());
        tag.setVideoId(VIDEO_ID);
        tag.setTagName(name);
        return tag;
    }
}
