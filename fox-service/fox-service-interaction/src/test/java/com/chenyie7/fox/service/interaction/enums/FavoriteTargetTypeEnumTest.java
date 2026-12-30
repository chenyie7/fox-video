package com.chenyie7.fox.service.interaction.enums;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * FavoriteTargetTypeEnumTest。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
class FavoriteTargetTypeEnumTest {

    @Test
    void shouldResolveVideoByCode() {
        assertEquals(1, FavoriteTargetTypeEnum.VIDEO.getCode());
        assertEquals(FavoriteTargetTypeEnum.VIDEO, FavoriteTargetTypeEnum.fromCode(1));
    }

    @Test
    void shouldReturnNullForUnknownCode() {
        assertNull(FavoriteTargetTypeEnum.fromCode(null));
        assertNull(FavoriteTargetTypeEnum.fromCode(99));
    }
}
