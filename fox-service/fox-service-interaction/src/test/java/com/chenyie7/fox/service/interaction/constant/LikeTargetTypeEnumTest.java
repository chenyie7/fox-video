package com.chenyie7.fox.service.interaction.constant;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * {@link LikeTargetTypeEnum} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
class LikeTargetTypeEnumTest {

    @Test
    void shouldExposeExpectedCodeForVideo() {
        assertEquals(1, LikeTargetTypeEnum.VIDEO.getCode());
    }
}
