package com.chenyie7.fox.service.video.constant;

/**
 * 视频稿件状态常量。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
public final class VideoStatus {

    /**
     * 草稿
     */
    public static final int DRAFT = 0;

    /**
     * 待审核
     */
    public static final int PENDING_REVIEW = 1;

    /**
     * 已通过
     */
    public static final int APPROVED = 2;

    /**
     * 已驳回
     */
    public static final int REJECTED = 3;

    /**
     * 已下架
     */
    public static final int TAKEN_DOWN = 4;

    private VideoStatus() {
    }
}
