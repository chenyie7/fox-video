package com.chenyie7.fox.service.video.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.service.video.exception.VideoErrorCodeEnum;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * {@link VideoTagRules} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
class VideoTagRulesTest {

    @Test
    void shouldReturnNullWhenTagsNotProvided() {
        assertNull(VideoTagRules.normalize(null));
    }

    @Test
    void shouldTrimDeduplicateAndIgnoreBlankTags() {
        List<String> result = VideoTagRules.normalize(Arrays.asList(" a ", "a", "  ", null, "b", "b"));

        assertEquals(Arrays.asList("a", "b"), result);
    }

    @Test
    void shouldAllowExactlyFiveDistinctTags() {
        List<String> result = VideoTagRules.normalize(Arrays.asList("1", "2", "3", "4", "5", "1"));

        assertEquals(5, result.size());
    }

    @Test
    void shouldRejectMoreThanFiveDistinctTags() {
        BizException ex = assertThrows(BizException.class,
                () -> VideoTagRules.normalize(Arrays.asList("1", "2", "3", "4", "5", "6")));

        assertEquals(VideoErrorCodeEnum.VIDEO_TAG_COUNT_EXCEEDED.getCode(), ex.getCode());
    }

    @Test
    void shouldAllowTwentyCharacterTagAndRejectTwentyOneCharacterTag() {
        String twenty = "a".repeat(20);
        assertEquals(Collections.singletonList(twenty), VideoTagRules.normalize(Collections.singletonList(twenty)));

        BizException ex = assertThrows(BizException.class,
                () -> VideoTagRules.normalize(Collections.singletonList("a".repeat(21))));

        assertEquals(VideoErrorCodeEnum.VIDEO_TAG_INVALID.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectControlCharactersInTag() {
        BizException ex = assertThrows(BizException.class,
                () -> VideoTagRules.normalize(Collections.singletonList("a\nb")));

        assertEquals(VideoErrorCodeEnum.VIDEO_TAG_INVALID.getCode(), ex.getCode());
    }

    @Test
    void shouldValidateStoredTags() {
        VideoTagRules.validateStored(Collections.emptyList());
        VideoTagRules.validateStored(Arrays.asList("a", "b"));

        BizException tooMany = assertThrows(BizException.class,
                () -> VideoTagRules.validateStored(Arrays.asList("1", "2", "3", "4", "5", "6")));
        BizException invalid = assertThrows(BizException.class,
                () -> VideoTagRules.validateStored(new ArrayList<>(Collections.singletonList(" ".repeat(21)))));

        assertEquals(VideoErrorCodeEnum.VIDEO_TAG_COUNT_EXCEEDED.getCode(), tooMany.getCode());
        assertEquals(VideoErrorCodeEnum.VIDEO_TAG_INVALID.getCode(), invalid.getCode());
        assertTrue(VideoTagRules.normalize(Collections.emptyList()).isEmpty());
    }
}
