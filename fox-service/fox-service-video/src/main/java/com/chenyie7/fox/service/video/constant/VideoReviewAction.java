package com.chenyie7.fox.service.video.constant;

/**
 * 视频审核流水动作常量。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
public final class VideoReviewAction {

    /**
     * 提交
     */
    public static final int SUBMIT = 1;

    /**
     * 通过
     */
    public static final int APPROVE = 2;

    /**
     * 驳回
     */
    public static final int REJECT = 3;

    /**
     * 下架
     */
    public static final int TAKEDOWN = 4;

    /**
     * 恢复上架
     */
    public static final int RELIST = 5;

    /**
     * 撤回
     */
    public static final int WITHDRAW = 6;

    private VideoReviewAction() {
    }
}
