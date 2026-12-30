package com.chenyie7.fox.service.interaction.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * FavoriteErrorCodeEnumTest。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
class FavoriteErrorCodeEnumTest {

    @Test
    void shouldExposeExpectedCodesAndMessages() {
        assertEquals("A14001", FavoriteErrorCodeEnum.FOLDER_NOT_FOUND.getCode());
        assertEquals("A14002", FavoriteErrorCodeEnum.FOLDER_LIMIT_EXCEEDED.getCode());
        assertEquals("A14003", FavoriteErrorCodeEnum.FOLDER_NAME_DUPLICATE.getCode());
        assertEquals("A14004", FavoriteErrorCodeEnum.DEFAULT_FOLDER_CANNOT_DELETE.getCode());
        assertEquals("A14005", FavoriteErrorCodeEnum.FOLDER_ITEM_LIMIT_EXCEEDED.getCode());
        assertEquals("A14006", FavoriteErrorCodeEnum.TARGET_TYPE_UNSUPPORTED.getCode());
        assertEquals("A14007", FavoriteErrorCodeEnum.TARGET_NOT_FOUND.getCode());
        assertEquals("A14008", FavoriteErrorCodeEnum.INVALID_FOLDER_SORT.getCode());
        assertEquals("默认收藏夹不能删除", FavoriteErrorCodeEnum.DEFAULT_FOLDER_CANNOT_DELETE.getMessage());
    }

    @Test
    void shouldUseUniqueCodes() {
        Set<String> codes = new HashSet<>();
        for (FavoriteErrorCodeEnum errorCode : FavoriteErrorCodeEnum.values()) {
            codes.add(errorCode.getCode());
        }
        assertEquals(FavoriteErrorCodeEnum.values().length, codes.size());
    }
}
