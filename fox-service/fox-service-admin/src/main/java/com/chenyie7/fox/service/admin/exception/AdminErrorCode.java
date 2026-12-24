package com.chenyie7.fox.service.admin.exception;

import com.chenyie7.fox.common.exception.ErrorCode;

/**
 * 管理后台模块错误码。
 */
public enum AdminErrorCode implements ErrorCode {

    ADMIN_NOT_FOUND("A16001", "管理员不存在"),

    ADMIN_DISABLED("A16002", "管理员账号已禁用");

    private final String code;

    private final String message;

    AdminErrorCode(String code, String message) {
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
