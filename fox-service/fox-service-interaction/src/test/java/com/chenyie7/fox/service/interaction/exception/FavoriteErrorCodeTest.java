package com.chenyie7.fox.service.interaction.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * FavoriteErrorCodeTest。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
class FavoriteErrorCodeTest {

    @Test
    void shouldExposeExpectedCodesAndMessages() {
        assertEquals("A14001", FavoriteErrorCode.FOLDER_NOT_FOUND.getCode());
        assertEquals("A14002", FavoriteErrorCode.FOLDER_LIMIT_EXCEEDED.getCode());
        assertEquals("A14003", FavoriteErrorCode.FOLDER_NAME_DUPLICATE.getCode());
        assertEquals("A14004", FavoriteErrorCode.DEFAULT_FOLDER_CANNOT_DELETE.getCode());
        assertEquals("A14005", FavoriteErrorCode.FOLDER_ITEM_LIMIT_EXCEEDED.getCode());
        assertEquals("A14006", FavoriteErrorCode.TARGET_TYPE_UNSUPPORTED.getCode());
        assertEquals("A14007", FavoriteErrorCode.TARGET_NOT_FOUND.getCode());
        assertEquals("A14008", FavoriteErrorCode.INVALID_FOLDER_SORT.getCode());
        assertEquals("默认收藏夹不能删除", FavoriteErrorCode.DEFAULT_FOLDER_CANNOT_DELETE.getMessage());
    }

    @Test
    void shouldUseUniqueCodes() {
        Set<String> codes = new HashSet<>();
        for (FavoriteErrorCode errorCode : FavoriteErrorCode.values()) {
            codes.add(errorCode.getCode());
        }
        assertEquals(FavoriteErrorCode.values().length, codes.size());
    }
}
