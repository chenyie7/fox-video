package com.chenyie7.fox.service.video.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.chenyie7.fox.common.entity.BaseEntity;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 视频稿件。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName("fox_video")
public class Video extends BaseEntity {

    /**
     * 作者用户 ID
     */
    private Long userId;

    /**
     * 标题
     */
    private String title;

    /**
     * 简介
     */
    private String intro;

    /**
     * 封面相对路径
     */
    private String coverPath;

    /**
     * 视频源相对路径
     */
    private String sourcePath;

    /**
     * 分类 ID，0 表示未选择
     */
    private Long categoryId;

    /**
     * 状态：0 草稿，1 待审核，2 已通过，3 已驳回，4 已下架
     */
    private Integer status;

    /**
     * 最近一次审核管理员 ID
     */
    private Long reviewAdminId;

    /**
     * 最近一次审核时间
     */
    private LocalDateTime reviewTime;

    /**
     * 驳回或下架原因
     */
    private String rejectReason;

    /**
     * 播放次数
     */
    private Long viewCount;

    /**
     * 最近一次审核通过发布时间
     */
    private LocalDateTime publishTime;

    /**
     * 乐观锁版本号
     */
    private Integer version;
}
