package com.chenyie7.fox.service.interaction.enums;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * FavoriteVisibilityTest。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
class FavoriteVisibilityTest {

    @Test
    void shouldResolveVisibilityByCode() {
        assertEquals(1, FavoriteVisibility.PUBLIC.getCode());
        assertEquals(2, FavoriteVisibility.PRIVATE.getCode());
        assertEquals(FavoriteVisibility.PUBLIC, FavoriteVisibility.fromCode(1));
        assertEquals(FavoriteVisibility.PRIVATE, FavoriteVisibility.fromCode(2));
    }

    @Test
    void shouldReturnNullForUnknownVisibilityCode() {
        assertNull(FavoriteVisibility.fromCode(null));
        assertNull(FavoriteVisibility.fromCode(99));
    }
}
