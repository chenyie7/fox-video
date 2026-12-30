package com.chenyie7.fox.service.interaction.dto;

import com.chenyie7.fox.service.interaction.enums.FavoriteVisibilityEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 新建收藏夹请求。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
@Schema(description = "新建收藏夹请求")
public class FolderCreateRequest {

    /**
     * 收藏夹名称，1-30 字
     */
    @Schema(description = "收藏夹名称，去除首尾空白后 1-30 字，同一用户下不可重复", example = "我的收藏",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank
    @Size(max = 30)
    @Pattern(regexp = "^.*\\S.*$")
    private String name;

    /**
     * 收藏夹简介，最多 200 字
     */
    @Schema(description = "收藏夹简介，最多 200 字（可空）", example = "平时收藏的视频",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 200)
    private String description;

    /**
     * 可见性，缺省为 PRIVATE
     */
    @Schema(description = "可见性：PUBLIC（公开）、PRIVATE（私密）；可空，缺省为 PRIVATE", example = "PRIVATE",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private FavoriteVisibilityEnum visibility;
}
