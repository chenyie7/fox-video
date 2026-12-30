package com.chenyie7.fox.service.auth.exception;

import com.chenyie7.fox.common.exception.ErrorCode;

/**
 * 管理端认证模块错误码。
 */
public enum AdminAuthErrorCodeEnum implements ErrorCode {

    ADMIN_LOGIN_FAILED("A16003", "用户名或密码错误");

    private final String code;

    private final String message;

    AdminAuthErrorCodeEnum(String code, String message) {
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
