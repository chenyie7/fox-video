package com.chenyie7.fox.service.interaction.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * 删除收藏夹请求。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
public class FolderDeleteRequest {

    /**
     * 收藏夹 ID
     */
    @NotNull(message = "收藏夹ID不能为空")
    private Long folderId;
}
