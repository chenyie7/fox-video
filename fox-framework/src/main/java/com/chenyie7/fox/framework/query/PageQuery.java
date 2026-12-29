package com.chenyie7.fox.framework.query;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Setter;
import lombok.ToString;

/**
 * 分页查询基类。分页查询参数 DTO 统一继承该类，复用页码/每页条数校验与分页对象构建。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Setter
@ToString
@Schema(description = "分页查询参数")
public class PageQuery {

    /**
     * 默认页码
     */
    public static final int DEFAULT_PAGE_NUM = 1;

    /**
     * 默认每页条数
     */
    public static final int DEFAULT_PAGE_SIZE = 20;

    /**
     * 每页最大条数
     */
    public static final int MAX_PAGE_SIZE = 100;

    /**
     * 页码，从 1 开始
     */
    @Min(value = 1, message = "页码最小为 1")
    @Schema(description = "页码，从 1 开始，默认 1", example = "1", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private Integer pageNum;

    /**
     * 每页条数
     */
    @Min(value = 1, message = "每页条数最小为 1")
    @Max(value = MAX_PAGE_SIZE, message = "每页条数最大为 100")
    @Schema(description = "每页条数，默认 20，最大 100", example = "20", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private Integer pageSize;

    /**
     * 规范化后的页码。
     */
    public int resolvePageNum() {
        return pageNum == null || pageNum < 1 ? DEFAULT_PAGE_NUM : pageNum;
    }

    /**
     * 规范化后的每页条数。
     */
    public int resolvePageSize() {
        return pageSize == null || pageSize < 1 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
    }

    /**
     * 获取页码，未传时返回默认页码。
     */
    public Integer getPageNum() {
        return resolvePageNum();
    }

    /**
     * 获取每页条数，未传时返回默认条数。
     */
    public Integer getPageSize() {
        return resolvePageSize();
    }

    /**
     * 构建 MyBatis-Plus 分页对象。
     */
    public <T> Page<T> toPage() {
        return new Page<>(resolvePageNum(), resolvePageSize());
    }
}
