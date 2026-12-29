package com.chenyie7.fox.service.video.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.service.video.constant.VideoStatus;
import com.chenyie7.fox.service.video.entity.Video;
import com.chenyie7.fox.service.video.mapper.VideoMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * {@link VideoCommentTargetResolver} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@ExtendWith(MockitoExtension.class)
class VideoCommentTargetResolverTest {

    private static final Long VIDEO_ID = 1001L;

    private static final Long OWNER_ID = 900001L;

    @Mock
    private VideoMapper videoMapper;

    private VideoCommentTargetResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new VideoCommentTargetResolver(videoMapper);
    }

    @Test
    void shouldReturnOwnerIdWhenResolvingApprovedLiveVideo() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(video(VideoStatus.APPROVED, false));

        Long result = resolver.resolveCommentableOwnerId(VIDEO_ID);

        assertEquals(OWNER_ID, result);
    }

    @Test
    void shouldReturnNullWhenResolvingNonApprovedVideo() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(video(VideoStatus.TAKEN_DOWN, false));

        assertNull(resolver.resolveCommentableOwnerId(VIDEO_ID));
    }

    @Test
    void shouldReturnNullWhenResolvingDeletedVideo() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(video(VideoStatus.APPROVED, true));

        assertNull(resolver.resolveCommentableOwnerId(VIDEO_ID));
    }

    @Test
    void shouldReturnNullWhenResolvingMissingVideo() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(null);

        assertNull(resolver.resolveCommentableOwnerId(VIDEO_ID));
    }

    @Test
    void shouldReturnNullAndSkipMapperWhenResolvingNullVideoId() {
        assertNull(resolver.resolveCommentableOwnerId(null));
        verifyNoInteractions(videoMapper);
    }

    @Test
    void shouldReturnOwnerIdWhenFindingTakenDownVideoOwner() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(video(VideoStatus.TAKEN_DOWN, false));

        Long result = resolver.findOwnerId(VIDEO_ID);

        assertEquals(OWNER_ID, result);
    }

    @Test
    void shouldReturnNullWhenFindingMissingVideoOwner() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(null);

        assertNull(resolver.findOwnerId(VIDEO_ID));
    }

    @Test
    void shouldReturnNullWhenFindingDeletedVideoOwner() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(video(VideoStatus.APPROVED, true));

        assertNull(resolver.findOwnerId(VIDEO_ID));
    }

    @Test
    void shouldReturnNullAndSkipMapperWhenFindingOwnerWithNullVideoId() {
        assertNull(resolver.findOwnerId(null));
        verifyNoInteractions(videoMapper);
    }

    private Video video(int status, boolean deleted) {
        Video video = new Video();
        video.setId(VIDEO_ID);
        video.setUserId(OWNER_ID);
        video.setStatus(status);
        video.setDeleted(deleted);
        return video;
    }
}
