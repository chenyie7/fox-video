package com.chenyie7.fox.service.interaction.enums;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * FavoriteVisibilityEnumTest。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
class FavoriteVisibilityEnumTest {

    @Test
    void shouldResolveVisibilityByCode() {
        assertEquals(1, FavoriteVisibilityEnum.PUBLIC.getCode());
        assertEquals(2, FavoriteVisibilityEnum.PRIVATE.getCode());
        assertEquals(FavoriteVisibilityEnum.PUBLIC, FavoriteVisibilityEnum.fromCode(1));
        assertEquals(FavoriteVisibilityEnum.PRIVATE, FavoriteVisibilityEnum.fromCode(2));
    }

    @Test
    void shouldReturnNullForUnknownVisibilityCode() {
        assertNull(FavoriteVisibilityEnum.fromCode(null));
        assertNull(FavoriteVisibilityEnum.fromCode(99));
    }
}
