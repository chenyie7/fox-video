package com.chenyie7.fox.service.interaction.vo;

import com.chenyie7.fox.service.interaction.enums.FavoriteVisibilityEnum;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "收藏夹信息")
public class FavoriteFolderVO {

    /**
     * 收藏夹 ID
     */
    @Schema(description = "收藏夹 ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long folderId;

    /**
     * 收藏夹名称
     */
    @Schema(description = "收藏夹名称", example = "我的收藏", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    /**
     * 收藏夹简介
     */
    @Schema(description = "收藏夹简介；可空，未设置时为 null", example = "平时收藏的视频",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String description;

    /**
     * 可见性
     */
    @Schema(description = "可见性：PUBLIC（公开）、PRIVATE（私密）", example = "PRIVATE",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private FavoriteVisibilityEnum visibility;

    /**
     * 是否默认收藏夹（对外 JSON 字段名保持 isDefault）
     */
    @Schema(description = "是否为默认收藏夹（对外 JSON 字段名为 isDefault）", example = "false",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Boolean defaultFlag;

    /**
     * 对外输出 isDefault 字段名。
     */
    @JsonProperty("isDefault")
    public Boolean getDefaultFlag() {
        return defaultFlag;
    }

    /**
     * 排序值
     */
    @Schema(description = "排序值，按升序排列，默认收藏夹为 0", example = "0",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer sortOrder;

    /**
     * 收藏夹内明细数
     */
    @Schema(description = "收藏夹内明细数（不含已删除明细）", example = "5",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private long itemCount;

    /**
     * 是否包含指定目标；未传目标参数时为 null
     */
    @Schema(description = "是否包含指定目标；可空，未传 targetType 与 targetId 时不返回该字段（JSON 中省略）",
            example = "true", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Boolean containsTarget;
}
