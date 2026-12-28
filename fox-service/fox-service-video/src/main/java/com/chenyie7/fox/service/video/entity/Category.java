package com.chenyie7.fox.service.video.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.chenyie7.fox.common.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 视频分类。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName("fox_category")
public class Category extends BaseEntity {

    /**
     * 分类名称
     */
    private String name;

    /**
     * 排序值，升序展示
     */
    private Integer sortOrder;
}
