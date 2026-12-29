package com.chenyie7.fox.service.video.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 创建分类请求。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Getter
@Setter
@ToString
public class CategoryCreateRequest {

    /**
     * 分类名称
     */
    @NotBlank(message = "分类名称不能为空")
    @Size(max = 50, message = "分类名称长度不能超过 50 位")
    private String name;

    /**
     * 排序值，未传默认 0
     */
    private Integer sortOrder;
}
