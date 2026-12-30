package com.chenyie7.fox.service.video.api;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.service.interaction.enums.FavoriteTargetTypeEnum;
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
 * {@link VideoFavoriteTargetValidator} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-29
 */
@ExtendWith(MockitoExtension.class)
class VideoFavoriteTargetValidatorTest {

    private static final Long VIDEO_ID = 1001L;

    @Mock
    private VideoMapper videoMapper;

    private VideoFavoriteTargetValidator validator;

    @BeforeEach
    void setUp() {
        validator = new VideoFavoriteTargetValidator(videoMapper);
    }

    @Test
    void shouldReturnVideoTargetType() {
        assertTrue(FavoriteTargetTypeEnum.VIDEO == validator.targetType());
    }

    @Test
    void shouldBeFavoritableWhenVideoApprovedAndNotDeleted() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(video(VideoStatus.APPROVED, false));

        assertTrue(validator.isFavoritable(VIDEO_ID));
    }

    @ParameterizedTest
    @ValueSource(ints = {VideoStatus.DRAFT, VideoStatus.PENDING_REVIEW,
            VideoStatus.REJECTED, VideoStatus.TAKEN_DOWN})
    void shouldNotBeFavoritableWhenVideoNotApproved(int status) {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(video(status, false));

        assertFalse(validator.isFavoritable(VIDEO_ID));
    }

    @Test
    void shouldNotBeFavoritableWhenVideoDeleted() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(video(VideoStatus.APPROVED, true));

        assertFalse(validator.isFavoritable(VIDEO_ID));
    }

    @Test
    void shouldNotBeFavoritableWhenVideoMissing() {
        when(videoMapper.selectById(VIDEO_ID)).thenReturn(null);

        assertFalse(validator.isFavoritable(VIDEO_ID));
    }

    @Test
    void shouldNotBeFavoritableAndSkipMapperWhenVideoIdNull() {
        assertFalse(validator.isFavoritable(null));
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
