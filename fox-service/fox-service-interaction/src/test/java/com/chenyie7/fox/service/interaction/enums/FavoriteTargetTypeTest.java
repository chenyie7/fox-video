package com.chenyie7.fox.service.interaction.enums;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * FavoriteTargetTypeTest。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
class FavoriteTargetTypeTest {

    @Test
    void shouldResolveVideoByCodeAndName() {
        assertEquals(1, FavoriteTargetType.VIDEO.getCode());
        assertEquals(FavoriteTargetType.VIDEO, FavoriteTargetType.fromName("VIDEO"));
        assertEquals(FavoriteTargetType.VIDEO, FavoriteTargetType.fromCode(1));
    }

    @Test
    void shouldReturnNullForUnknownNameOrCode() {
        assertNull(FavoriteTargetType.fromName(null));
        assertNull(FavoriteTargetType.fromName("video"));
        assertNull(FavoriteTargetType.fromName("AUDIO"));
        assertNull(FavoriteTargetType.fromCode(null));
        assertNull(FavoriteTargetType.fromCode(99));
    }
}
