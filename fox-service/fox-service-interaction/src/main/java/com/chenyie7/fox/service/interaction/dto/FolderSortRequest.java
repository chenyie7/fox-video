package com.chenyie7.fox.service.interaction.dto;

import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * 收藏夹排序请求，传入用户全部收藏夹 ID 的完整顺序。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
public class FolderSortRequest {

    /**
     * 收藏夹 ID 顺序列表
     */
    @Size(max = 20, message = "收藏夹ID数量不能超过 20 个")
    private List<Long> folderIds;
}
