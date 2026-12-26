package com.chenyie7.fox.framework.query;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.junit.jupiter.api.Test;

/**
 * PageQueryTest。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
class PageQueryTest {

    @Test
    void shouldUseDefaultPaginationValuesWhenNotProvided() {
        PageQuery query = new PageQuery();

        assertEquals(1, query.resolvePageNum());
        assertEquals(20, query.resolvePageSize());
        Page<Object> page = query.toPage();
        assertEquals(1L, page.getCurrent());
        assertEquals(20L, page.getSize());
    }

    @Test
    void shouldUseProvidedPaginationValuesWhenValid() {
        PageQuery query = new PageQuery();
        query.setPageNum(3);
        query.setPageSize(50);

        Page<Object> page = query.toPage();

        assertEquals(3, query.resolvePageNum());
        assertEquals(50, query.resolvePageSize());
        assertEquals(3L, page.getCurrent());
        assertEquals(50L, page.getSize());
    }

    @Test
    void shouldFallbackToDefaultsWhenPageValuesAreNullOrNonPositive() {
        PageQuery query = new PageQuery();
        query.setPageNum(null);
        query.setPageSize(0);

        assertEquals(1, query.resolvePageNum());
        assertEquals(20, query.resolvePageSize());
    }

    @Test
    void shouldClampPageSizeToMaximumWhenExceedsLimit() {
        PageQuery query = new PageQuery();
        query.setPageNum(2);
        query.setPageSize(1000);

        Page<Object> page = query.toPage();

        assertEquals(100, query.resolvePageSize());
        assertEquals(2L, page.getCurrent());
        assertEquals(100L, page.getSize());
    }
}
