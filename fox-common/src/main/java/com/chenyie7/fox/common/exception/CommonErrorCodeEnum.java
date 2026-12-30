package com.chenyie7.fox.common.exception;

/**
 * 通用错误码。
 */
public enum CommonErrorCodeEnum implements ErrorCode {

    SUCCESS("00000", "成功"),

    // A1xxx：用户端 / 通用请求错误
    BAD_REQUEST("A10000", "请求参数错误"),
    METHOD_NOT_ALLOWED("A10001", "请求方法不支持"),
    NOT_FOUND("A10002", "资源不存在"),
    TOO_MANY_REQUESTS("A10003", "请求过于频繁"),
    CONFLICT("A10004", "资源冲突"),
    BUSINESS_ERROR("A10005", "业务处理失败"),

    // A11xx：认证
    UNAUTHORIZED("A11000", "未登录或登录已过期"),
    FORBIDDEN("A11001", "无权限访问"),

    // B：系统错误
    INTERNAL_ERROR("B90000", "系统内部错误");

    private final String code;
    private final String message;

    CommonErrorCodeEnum(String code, String message) {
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
