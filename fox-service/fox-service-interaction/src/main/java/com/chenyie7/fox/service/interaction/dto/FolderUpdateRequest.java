package com.chenyie7.fox.service.interaction.dto;

import com.chenyie7.fox.service.interaction.enums.FavoriteVisibility;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 修改收藏夹请求，只更新非空字段。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
public class FolderUpdateRequest {

    /**
     * 收藏夹 ID
     */
    @NotNull(message = "收藏夹ID不能为空")
    private Long folderId;

    /**
     * 收藏夹名称，1-30 字
     */
    @Size(max = 30, message = "收藏夹名称长度不能超过 30 字")
    @Pattern(regexp = "^.*\\S.*$", message = "收藏夹名称不能为空")
    private String name;

    /**
     * 收藏夹简介，最多 200 字
     */
    @Size(max = 200, message = "收藏夹简介长度不能超过 200 字")
    private String description;

    /**
     * 可见性
     */
    private FavoriteVisibility visibility;
}
