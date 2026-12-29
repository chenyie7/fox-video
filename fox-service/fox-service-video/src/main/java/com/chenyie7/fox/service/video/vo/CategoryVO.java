package com.chenyie7.fox.service.video.vo;

import com.chenyie7.fox.service.video.entity.Category;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 分类展示结果。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Schema(description = "分类展示结果")
@Getter
@Setter
@ToString
public class CategoryVO {

    /**
     * 分类 ID
     */
    @Schema(description = "分类 ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long id;

    /**
     * 分类名称
     */
    @Schema(description = "分类名称", example = "音乐", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    public static CategoryVO from(Category category) {
        CategoryVO vo = new CategoryVO();
        vo.setId(category.getId());
        vo.setName(category.getName());
        return vo;
    }
}
