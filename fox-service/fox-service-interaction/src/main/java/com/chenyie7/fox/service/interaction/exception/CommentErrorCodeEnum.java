package com.chenyie7.fox.service.interaction.exception;

import com.chenyie7.fox.common.exception.ErrorCode;

/**
 * 互动模块错误码。
 */
public enum CommentErrorCodeEnum implements ErrorCode {

    COMMENT_NOT_FOUND("A14201", "评论不存在或已删除"),

    TARGET_NOT_FOUND("A14202", "视频不存在或暂不可评论"),

    NO_PERMISSION("A14203", "无权删除该评论");

    private final String code;

    private final String message;

    CommentErrorCodeEnum(String code, String message) {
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
