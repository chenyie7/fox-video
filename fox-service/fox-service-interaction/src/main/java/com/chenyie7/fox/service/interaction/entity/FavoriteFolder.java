package com.chenyie7.fox.service.interaction.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chenyie7.fox.common.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 收藏夹。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName("fox_favorite_folder")
public class FavoriteFolder extends BaseEntity {

    /**
     * 所属用户 ID
     */
    private Long userId;

    /**
     * 收藏夹名称
     */
    private String name;

    /**
     * 收藏夹简介
     */
    private String description;

    /**
     * 可见性编码：1 公开，2 私密
     */
    private Integer visibility;

    /**
     * 是否默认收藏夹
     */
    @TableField("is_default")
    private Boolean defaultFlag;

    /**
     * 排序值，升序展示
     */
    private Integer sortOrder;
}
