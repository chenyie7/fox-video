package com.chenyie7.fox.service.file.exception;

import com.chenyie7.fox.common.exception.ErrorCode;

/**
 * 文件模块错误码。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
public enum FileErrorCodeEnum implements ErrorCode {

    /**
     * 上传任务不存在
     */
    TASK_NOT_FOUND("A17001", "上传任务不存在"),

    /**
     * 无权操作该上传任务
     */
    TASK_FORBIDDEN("A17002", "无权操作该上传任务"),

    /**
     * 不支持的上传场景
     */
    SCENE_NOT_SUPPORTED("A17003", "不支持的上传场景"),

    /**
     * 文件名不合法
     */
    FILE_NAME_INVALID("A17004", "文件名不合法"),

    /**
     * 不支持的文件扩展名
     */
    EXTENSION_NOT_ALLOWED("A17005", "不支持的文件扩展名"),

    /**
     * 文件实际类型与扩展名不匹配
     */
    CONTENT_TYPE_MISMATCH("A17006", "文件实际类型与扩展名不匹配"),

    /**
     * 文件大小必须大于 0
     */
    FILE_SIZE_INVALID("A17007", "文件大小必须大于 0"),

    /**
     * 文件大小超过场景限制
     */
    FILE_TOO_LARGE("A17008", "文件大小超过场景限制"),

    /**
     * 分片号不合法
     */
    INVALID_PART_NUMBER("A17009", "分片号不合法"),

    /**
     * 上传任务已过期
     */
    TASK_EXPIRED("A17010", "上传任务已过期"),

    /**
     * 上传任务已取消
     */
    TASK_CANCELLED("A17011", "上传任务已取消"),

    /**
     * 上传任务已完成
     */
    TASK_COMPLETED("A17012", "上传任务已完成"),

    /**
     * 上传任务已失败
     */
    TASK_FAILED("A17013", "上传任务已失败"),

    /**
     * 上传分片不完整
     */
    PARTS_INCOMPLETE("A17014", "上传分片不完整"),

    /**
     * 分片 ETag 不匹配
     */
    PART_ETAG_MISMATCH("A17015", "分片 ETag 不匹配"),

    /**
     * 文件实际大小与声明大小不一致
     */
    FILE_SIZE_MISMATCH("A17016", "文件实际大小与声明大小不一致"),

    /**
     * 文件存储服务异常
     */
    STORAGE_ERROR("A17017", "文件存储服务异常"),

    /**
     * 当前任务状态不允许该操作
     */
    TASK_STATUS_INVALID("A17018", "当前任务状态不允许该操作"),

    /**
     * 文件不存在（不存在、已删除或不属于当前用户）
     */
    FILE_NOT_FOUND("A17019", "文件不存在"),

    /**
     * 文件场景不匹配
     */
    SCENE_MISMATCH("A17020", "文件场景不匹配"),

    /**
     * 文件尚未上传完成
     */
    FILE_NOT_COMPLETED("A17021", "文件尚未上传完成"),

    /**
     * 分片号列表不能为空
     */
    SIGN_PART_LIST_EMPTY("A17022", "分片号列表不能为空"),

    /**
     * 单次签名分片数超过批量上限
     */
    SIGN_PARTS_EXCEEDED("A17023", "单次最多签名 {0} 个分片"),

    /**
     * 分片号重复
     */
    DUPLICATE_PART_NUMBER("A17024", "分片号不能重复"),

    /**
     * 合并请求缺少分片
     */
    COMPLETE_PARTS_REQUIRED("A17025", "合并请求缺少分片"),

    /**
     * 单次提交分片数超过批量上限
     */
    COMPLETE_PARTS_EXCEEDED("A17026", "单次最多提交 {0} 个分片"),

    /**
     * 分片号不能为空
     */
    PART_NUMBER_REQUIRED("A17027", "分片号不能为空"),

    /**
     * 分片 ETag 不能为空
     */
    PART_ETAG_REQUIRED("A17028", "分片 ETag 不能为空"),

    /**
     * 分片尚未上传
     */
    PART_NOT_UPLOADED("A17029", "分片 {0} 尚未上传"),

    /**
     * 分片 ETag 不匹配（携带分片号）
     */
    PART_ETAG_NOT_MATCHED("A17030", "分片 {0} 的 ETag 不匹配"),

    /**
     * 缺少指定分片
     */
    PARTS_MISSING("A17031", "缺少分片: {0}"),

    /**
     * 上传会话不存在或已失效
     */
    UPLOAD_SESSION_NOT_FOUND("A17032", "上传会话不存在或已失效");

    private final String code;

    private final String message;

    FileErrorCodeEnum(String code, String message) {
        this.code = code;
        this.message = message;
    }

    @Override
    public String getCode() {
        return code;
    }

    @Override
    public String getMessage() {
        return message;
    }
}
