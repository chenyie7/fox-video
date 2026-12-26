package com.chenyie7.fox.service.file.constant;

/**
 * 文件上传任务状态常量。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
public final class FileUploadStatus {

    /**
     * 上传中
     */
    public static final int UPLOADING = 1;

    /**
     * 已完成
     */
    public static final int COMPLETED = 2;

    /**
     * 已取消
     */
    public static final int CANCELLED = 3;

    /**
     * 失败
     */
    public static final int FAILED = 4;

    private FileUploadStatus() {
    }
}
