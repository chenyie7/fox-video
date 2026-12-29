package com.chenyie7.fox.service.interaction.model;

import lombok.Getter;
import lombok.Setter;

/**
 * 通用分组计数查询结果行。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
public class IdCount {

    /**
     * 分组键（收藏夹 ID 或目标 ID）
     */
    private Long id;

    /**
     * 计数
     */
    private Long count;
}
