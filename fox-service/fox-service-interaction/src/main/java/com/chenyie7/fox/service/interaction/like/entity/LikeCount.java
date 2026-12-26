package com.chenyie7.fox.service.interaction.like.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.chenyie7.fox.common.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 点赞计数。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName("fox_like_count")
public class LikeCount extends BaseEntity {

    /**
     * 目标类型编码：1 视频
     */
    private Integer targetType;

    /**
     * 目标 ID
     */
    private Long targetId;

    /**
     * 点赞数
     */
    private Long likeCount;
}
