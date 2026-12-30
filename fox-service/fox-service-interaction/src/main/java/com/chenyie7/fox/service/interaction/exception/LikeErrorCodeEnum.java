package com.chenyie7.fox.service.interaction.exception;

import com.chenyie7.fox.common.exception.ErrorCode;

/**
 * 互动模块点赞错误码（A143xx）。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
public enum LikeErrorCodeEnum implements ErrorCode {

    /**
     * 不支持的目标类型
     */
    TARGET_TYPE_NOT_SUPPORTED("A14301", "不支持的目标类型"),

    /**
     * 目标不存在或不可点赞
     */
    TARGET_NOT_LIKEABLE("A14302", "目标不存在或不可点赞"),

    /**
     * 目标 ID 不合法
     */
    TARGET_ID_INVALID("A14303", "目标 ID 不合法");

    private final String code;

    private final String message;

    LikeErrorCodeEnum(String code, String message) {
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
