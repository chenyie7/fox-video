package com.chenyie7.fox.service.user.exception;

import com.chenyie7.fox.common.exception.ErrorCode;

/**
 * 用户模块错误码。
 */
public enum UserErrorCodeEnum implements ErrorCode {

    USER_NOT_FOUND("A12001", "用户不存在"),

    USER_DISABLED("A12002", "账号已禁用");

    private final String code;

    private final String message;

    UserErrorCodeEnum(String code, String message) {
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
