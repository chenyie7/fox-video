package com.chenyie7.fox.service.video.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.chenyie7.fox.common.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 视频标签。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName("fox_video_tag")
public class VideoTag extends BaseEntity {

    /**
     * 视频稿件 ID
     */
    private Long videoId;

    /**
     * 标签名称
     */
    private String tagName;
}
