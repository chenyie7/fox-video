package com.chenyie7.fox.service.interaction.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * 取消收藏请求。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
public class FavoriteRemoveRequest {

    /**
     * 目标类型枚举名，如 VIDEO
     */
    @NotBlank(message = "收藏目标类型不能为空")
    private String targetType;

    /**
     * 目标 ID
     */
    @NotNull(message = "收藏目标ID不能为空")
    private Long targetId;

    /**
     * 收藏夹 ID 列表，缺省或为空时从全部收藏夹移除
     */
    @Size(max = 20, message = "收藏夹ID数量不能超过 20 个")
    private List<Long> folderIds;
}
