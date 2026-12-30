package com.chenyie7.fox.service.video.api;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.service.interaction.constant.LikeTargetTypeEnum;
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
 * {@link VideoLikeTargetValidator} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-29
 */
@ExtendWith(MockitoExtension.class)
class VideoLikeTargetValidatorTest {

    private static final Long VIDEO_ID = 1001L;

    @Mock
    private VideoMapper videoMapper;

    private VideoLikeTargetValidator validator;

    @BeforeEach
    void setUp() {
        validator = new VideoLikeTargetValidator(videoMapper);
    }

    @Test
    void shouldReturnVideoTargetType() {
        assertTrue(LikeTargetTypeEnum.VIDEO == validator.targetType());
    }

    @Test
    void shouldBeLikeableWhenVideoApprovedAndNotDeleted() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(video(VideoStatus.APPROVED, false));

        assertTrue(validator.isLikeable(VIDEO_ID));
    }

    @ParameterizedTest
    @ValueSource(ints = {VideoStatus.DRAFT, VideoStatus.PENDING_REVIEW,
            VideoStatus.REJECTED, VideoStatus.TAKEN_DOWN})
    void shouldNotBeLikeableWhenVideoNotApproved(int status) {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(video(status, false));

        assertFalse(validator.isLikeable(VIDEO_ID));
    }

    @Test
    void shouldNotBeLikeableWhenVideoDeleted() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(video(VideoStatus.APPROVED, true));

        assertFalse(validator.isLikeable(VIDEO_ID));
    }

    @Test
    void shouldNotBeLikeableWhenVideoMissing() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(null);

        assertFalse(validator.isLikeable(VIDEO_ID));
    }

    @Test
    void shouldNotBeLikeableAndSkipMapperWhenVideoIdNull() {
        assertFalse(validator.isLikeable(null));
        verifyNoInteractions(videoMapper);
    }

    private Video video(int status, boolean deleted) {
        Video video = new Video();
        video.setId(VIDEO_ID);
        video.setStatus(status);
        video.setDeleted(deleted);
        return video;
    }
}
