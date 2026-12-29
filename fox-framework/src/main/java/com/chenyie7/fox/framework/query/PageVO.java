package com.chenyie7.fox.framework.query;

import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "通用分页返回结果")
public class PageVO<T> {

    @Schema(description = "当前页数据列表，无数据时为空数组", requiredMode = Schema.RequiredMode.REQUIRED)
    private final List<T> records;

    @Schema(description = "总记录数", example = "100", requiredMode = Schema.RequiredMode.REQUIRED)
    private final long total;

    @Schema(description = "当前页码，从 1 开始", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private final long pageNum;

    @Schema(description = "每页条数", example = "20", requiredMode = Schema.RequiredMode.REQUIRED)
    private final long pageSize;

    public static <T> PageVO<T> of(List<T> records, long total, long pageNum, long pageSize) {
        return new PageVO<>(records, total, pageNum, pageSize);
    }
}
