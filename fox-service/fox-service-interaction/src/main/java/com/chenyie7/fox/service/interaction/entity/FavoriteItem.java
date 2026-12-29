package com.chenyie7.fox.service.interaction.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.chenyie7.fox.common.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 收藏明细。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName("fox_favorite_item")
public class FavoriteItem extends BaseEntity {

    /**
     * 收藏夹 ID
     */
    private Long folderId;

    /**
     * 所属用户 ID
     */
    private Long userId;

    /**
     * 目标类型编码：1 视频
     */
    private Integer targetType;

    /**
     * 目标 ID
     */
    private Long targetId;
}
