package com.chenyie7.fox.service.interaction.like.constant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * {@link LikeTargetType} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
class LikeTargetTypeTest {

    @Test
    void shouldExposeExpectedCodeForVideo() {
        assertEquals(1, LikeTargetType.VIDEO.getCode());
    }

    @Test
    void shouldResolveVideoFromEnumName() {
        assertEquals(LikeTargetType.VIDEO, LikeTargetType.fromName("VIDEO"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"video", " Video ", "\tVIDEO\n"})
    void shouldResolveVideoIgnoringCaseAndWhitespace(String name) {
        assertEquals(LikeTargetType.VIDEO, LikeTargetType.fromName(name));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "COMMENT", "UNKNOWN"})
    void shouldReturnNullWhenNameUnsupported(String name) {
        assertNull(LikeTargetType.fromName(name));
    }
}
