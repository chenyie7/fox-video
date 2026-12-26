package com.chenyie7.fox.service.interaction.vo;

import com.chenyie7.fox.service.interaction.enums.FavoriteVisibility;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 收藏夹信息。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
@Builder
@ToString
public class FavoriteFolderVO {

    /**
     * 收藏夹 ID
     */
    private Long folderId;

    /**
     * 收藏夹名称
     */
    private String name;

    /**
     * 收藏夹简介
     */
    private String description;

    /**
     * 可见性
     */
    private FavoriteVisibility visibility;

    /**
     * 是否默认收藏夹
     */
    private Boolean isDefault;

    /**
     * 排序值
     */
    private Integer sortOrder;

    /**
     * 收藏夹内明细数
     */
    private long itemCount;

    /**
     * 是否包含指定目标；未传目标参数时为 null
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Boolean containsTarget;
}
