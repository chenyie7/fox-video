package com.chenyie7.fox.framework.query;

import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

/**
 * 通用分页返回结果。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Getter
@ToString
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class PageVO<T> {

    private final List<T> records;

    private final long total;

    private final long pageNum;

    private final long pageSize;

    public static <T> PageVO<T> of(List<T> records, long total, long pageNum, long pageSize) {
        return new PageVO<>(records, total, pageNum, pageSize);
    }
}
