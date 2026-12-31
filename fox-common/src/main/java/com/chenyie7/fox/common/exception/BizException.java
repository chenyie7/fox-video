package com.chenyie7.fox.common.exception;

import java.text.MessageFormat;

/**
 * 业务异常。业务校验不通过时抛出，由全局异常处理器统一转为返回结果。
 * <p>
 * 传入占位符参数时，默认文案中的 {@code {0}}、{@code {1}} 等会按参数格式化；
 * 文案的实际国际化解析由框架层的消息解析器按请求语言完成。
 */
public class BizException extends RuntimeException {

    private final String code;

    private final ErrorCode errorCode;

    private final Object[] args;

    public BizException(ErrorCode errorCode) {
        this(errorCode, new Object[0]);
    }

    public BizException(ErrorCode errorCode, Object... args) {
        super(formatMessage(errorCode.getMessage(), args));
        this.code = errorCode.getCode();
        this.errorCode = errorCode;
        this.args = args == null ? new Object[0] : args.clone();
    }

    public BizException(String code, String message) {
        super(message);
        this.code = code;
        this.errorCode = null;
        this.args = new Object[0];
    }

    /**
     * 按占位符参数格式化文案；无参数时原样返回。
     */
    public static String formatMessage(String pattern, Object[] args) {
        if (pattern == null || args == null || args.length == 0) {
            return pattern;
        }
        return MessageFormat.format(pattern, args);
    }

    public String getCode() {
        return code;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public Object[] getArgs() {
        return args.clone();
    }
}
