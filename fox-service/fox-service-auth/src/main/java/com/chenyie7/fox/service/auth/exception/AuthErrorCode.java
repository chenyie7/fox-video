package com.chenyie7.fox.service.auth.exception;

import com.chenyie7.fox.common.exception.ErrorCode;

/**
 * 认证模块错误码。
 */
public enum AuthErrorCode implements ErrorCode {

    SMS_CODE_TOO_FREQUENT("A11002", "验证码发送过于频繁，请稍后再试"),

    SMS_CODE_INVALID("A11003", "验证码错误或已过期"),

    LOGIN_FAILED("A11004", "手机号或密码错误"),

    PASSWORD_NOT_SET("A11005", "未设置密码，请使用验证码登录"),

    ACCOUNT_NOT_FOUND("A11006", "账号不存在"),

    PHONE_ALREADY_REGISTERED("A11007", "手机号已注册");

    private final String code;

    private final String message;

    AuthErrorCode(String code, String message) {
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
