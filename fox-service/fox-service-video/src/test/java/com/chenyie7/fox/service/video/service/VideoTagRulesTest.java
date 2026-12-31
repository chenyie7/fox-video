package com.chenyie7.fox.service.video.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

    private static final int DEFAULT_MAX_TAGS = 5;

    private static final int DEFAULT_MAX_TAG_LENGTH = 20;

    @Test
    void shouldReturnEmptyListWhenTagsNotProvided() {
        assertTrue(VideoTagRules.normalize(null, DEFAULT_MAX_TAGS, DEFAULT_MAX_TAG_LENGTH).isEmpty());
    }

    @Test
    void shouldTrimDeduplicateAndIgnoreBlankTags() {
        List<String> result = VideoTagRules.normalize(Arrays.asList(" a ", "a", "  ", null, "b", "b"),
                DEFAULT_MAX_TAGS, DEFAULT_MAX_TAG_LENGTH);

        assertEquals(Arrays.asList("a", "b"), result);
    }

    @Test
    void shouldAllowExactlyFiveDistinctTags() {
        List<String> result = VideoTagRules.normalize(Arrays.asList("1", "2", "3", "4", "5", "1"),
                DEFAULT_MAX_TAGS, DEFAULT_MAX_TAG_LENGTH);

        assertEquals(5, result.size());
    }

    @Test
    void shouldRejectMoreThanFiveDistinctTags() {
        BizException ex = assertThrows(BizException.class,
                () -> VideoTagRules.normalize(Arrays.asList("1", "2", "3", "4", "5", "6"),
                        DEFAULT_MAX_TAGS, DEFAULT_MAX_TAG_LENGTH));

        assertEquals(VideoErrorCodeEnum.VIDEO_TAG_COUNT_EXCEEDED.getCode(), ex.getCode());
    }

    @Test
    void shouldAllowTwentyCharacterTagAndRejectTwentyOneCharacterTag() {
        String twenty = "a".repeat(20);
        assertEquals(Collections.singletonList(twenty),
                VideoTagRules.normalize(Collections.singletonList(twenty),
                        DEFAULT_MAX_TAGS, DEFAULT_MAX_TAG_LENGTH));

        BizException ex = assertThrows(BizException.class,
                () -> VideoTagRules.normalize(Collections.singletonList("a".repeat(21)),
                        DEFAULT_MAX_TAGS, DEFAULT_MAX_TAG_LENGTH));

        assertEquals(VideoErrorCodeEnum.VIDEO_TAG_INVALID.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectControlCharactersInTag() {
        BizException ex = assertThrows(BizException.class,
                () -> VideoTagRules.normalize(Collections.singletonList("a\nb"),
                        DEFAULT_MAX_TAGS, DEFAULT_MAX_TAG_LENGTH));

        assertEquals(VideoErrorCodeEnum.VIDEO_TAG_INVALID.getCode(), ex.getCode());
    }

    @Test
    void shouldValidateStoredTags() {
        VideoTagRules.validateStored(Collections.emptyList(), DEFAULT_MAX_TAGS, DEFAULT_MAX_TAG_LENGTH);
        VideoTagRules.validateStored(Arrays.asList("a", "b"), DEFAULT_MAX_TAGS, DEFAULT_MAX_TAG_LENGTH);

        BizException tooMany = assertThrows(BizException.class,
                () -> VideoTagRules.validateStored(Arrays.asList("1", "2", "3", "4", "5", "6"),
                        DEFAULT_MAX_TAGS, DEFAULT_MAX_TAG_LENGTH));
        BizException invalid = assertThrows(BizException.class,
                () -> VideoTagRules.validateStored(new ArrayList<>(Collections.singletonList(" ".repeat(21))),
                        DEFAULT_MAX_TAGS, DEFAULT_MAX_TAG_LENGTH));

        assertEquals(VideoErrorCodeEnum.VIDEO_TAG_COUNT_EXCEEDED.getCode(), tooMany.getCode());
        assertEquals(VideoErrorCodeEnum.VIDEO_TAG_INVALID.getCode(), invalid.getCode());
        assertTrue(VideoTagRules.normalize(Collections.emptyList(),
                DEFAULT_MAX_TAGS, DEFAULT_MAX_TAG_LENGTH).isEmpty());
    }

    @Test
    void shouldUseConfiguredMaxTagsWhenNormalizing() {
        List<String> result = VideoTagRules.normalize(Arrays.asList("a", "b"), 2, DEFAULT_MAX_TAG_LENGTH);

        assertEquals(Arrays.asList("a", "b"), result);

        BizException ex = assertThrows(BizException.class,
                () -> VideoTagRules.normalize(Arrays.asList("a", "b", "c"), 2, DEFAULT_MAX_TAG_LENGTH));
        assertEquals(VideoErrorCodeEnum.VIDEO_TAG_COUNT_EXCEEDED.getCode(), ex.getCode());
    }

    @Test
    void shouldUseConfiguredMaxTagLengthWhenNormalizing() {
        assertEquals(Collections.singletonList("abcd"),
                VideoTagRules.normalize(Collections.singletonList("abcd"), DEFAULT_MAX_TAGS, 4));

        BizException ex = assertThrows(BizException.class,
                () -> VideoTagRules.normalize(Collections.singletonList("abcde"), DEFAULT_MAX_TAGS, 4));
        assertEquals(VideoErrorCodeEnum.VIDEO_TAG_INVALID.getCode(), ex.getCode());
    }

    @Test
    void shouldUseConfiguredRulesWhenValidatingStoredTags() {
        BizException tooMany = assertThrows(BizException.class,
                () -> VideoTagRules.validateStored(Arrays.asList("a", "b"), 1, DEFAULT_MAX_TAG_LENGTH));
        BizException tooLong = assertThrows(BizException.class,
                () -> VideoTagRules.validateStored(Collections.singletonList("abc"), DEFAULT_MAX_TAGS, 2));

        assertEquals(VideoErrorCodeEnum.VIDEO_TAG_COUNT_EXCEEDED.getCode(), tooMany.getCode());
        assertEquals(VideoErrorCodeEnum.VIDEO_TAG_INVALID.getCode(), tooLong.getCode());
    }
}
