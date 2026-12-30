package com.chenyie7.fox.service.video.exception;

import com.chenyie7.fox.common.exception.ErrorCode;

/**
 * 视频模块错误码。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
public enum VideoErrorCodeEnum implements ErrorCode {

    VIDEO_NOT_FOUND("A13001", "稿件不存在"),

    VIDEO_STATUS_INVALID("A13002", "当前状态不允许该操作"),

    VIDEO_VERSION_CONFLICT("A13003", "稿件状态已变化，请刷新重试"),

    VIDEO_TITLE_REQUIRED("A13004", "标题不能为空"),

    VIDEO_TITLE_TOO_LONG("A13005", "标题长度不能超过 100 字"),

    VIDEO_INTRO_TOO_LONG("A13006", "简介长度不能超过 2000 字"),

    VIDEO_SOURCE_REQUIRED("A13007", "视频源不能为空"),

    VIDEO_COVER_REQUIRED("A13008", "封面不能为空"),

    VIDEO_CATEGORY_INVALID("A13009", "分类无效"),

    VIDEO_TAG_COUNT_EXCEEDED("A13010", "标签数量不能超过 5 个"),

    VIDEO_TAG_INVALID("A13011", "标签不合法"),

    VIDEO_REJECT_REASON_REQUIRED("A13012", "驳回理由不能为空"),

    VIDEO_TAKEDOWN_REASON_REQUIRED("A13013", "下架原因不能为空"),

    CATEGORY_NOT_FOUND("A13014", "分类不存在"),

    CATEGORY_NAME_DUPLICATE("A13015", "分类名称已存在"),

    CATEGORY_NAME_INVALID("A13016", "分类名称无效"),

    VIDEO_RESOURCE_PATH_INVALID("A13017", "资源路径不合法"),

    VIDEO_STORAGE_ERROR("A13018", "视频存储服务异常");

    private final String code;

    private final String message;

    VideoErrorCodeEnum(String code, String message) {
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
