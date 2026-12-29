package com.chenyie7.fox.service.video.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.service.interaction.coin.constant.CoinConstants;
import com.chenyie7.fox.service.video.constant.VideoStatus;
import com.chenyie7.fox.service.video.entity.Video;
import com.chenyie7.fox.service.video.mapper.VideoMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * {@link VideoCoinTargetResolver} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-29
 */
@ExtendWith(MockitoExtension.class)
class VideoCoinTargetResolverTest {

    private static final Long VIDEO_ID = 1001L;

    private static final Long AUTHOR_ID = 900001L;

    @Mock
    private VideoMapper videoMapper;

    private VideoCoinTargetResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new VideoCoinTargetResolver(videoMapper);
    }

    @Test
    void shouldReturnVideoTargetType() {
        assertEquals(CoinConstants.TARGET_TYPE_VIDEO, resolver.targetType());
    }

    @Test
    void shouldReturnAuthorIdWhenVideoApprovedAndNotDeleted() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(video(VideoStatus.APPROVED, false));

        assertEquals(AUTHOR_ID, resolver.resolveAuthorId(VIDEO_ID));
    }

    @ParameterizedTest
    @ValueSource(ints = {VideoStatus.DRAFT, VideoStatus.PENDING_REVIEW,
            VideoStatus.REJECTED, VideoStatus.TAKEN_DOWN})
    void shouldReturnNullWhenVideoNotApproved(int status) {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(video(status, false));

        assertNull(resolver.resolveAuthorId(VIDEO_ID));
    }

    @Test
    void shouldReturnNullWhenVideoDeleted() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(video(VideoStatus.APPROVED, true));

        assertNull(resolver.resolveAuthorId(VIDEO_ID));
    }

    @Test
    void shouldReturnNullWhenVideoMissing() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(null);

        assertNull(resolver.resolveAuthorId(VIDEO_ID));
    }

    @Test
    void shouldReturnNullAndSkipMapperWhenVideoIdNull() {
        assertNull(resolver.resolveAuthorId(null));
        verifyNoInteractions(videoMapper);
    }

    private Video video(int status, boolean deleted) {
        Video video = new Video();
        video.setId(VIDEO_ID);
        video.setUserId(AUTHOR_ID);
        video.setStatus(status);
        video.setDeleted(deleted);
        return video;
    }
}
