package com.chenyie7.fox.common.exception;

import java.text.MessageFormat;

/**
 * 业务异常。业务校验不通过时抛出，由全局异常处理器统一转为返回结果。
 * <p>
 * 仅携带错误码，禁止传入自定义整段文案：需要动态内容时通过 {@link #of(ErrorCode, Object...)} 传入占位符参数，
 * 占位符参数统一转为字符串后再代入 {@code {0}}、{@code {1}} 等占位符，避免数字千分位等本地化格式差异；
 * 实际文案的国际化解析由框架层按请求语言完成。文案中若需输出单引号，按 {@link MessageFormat} 规则写作 {@code ''}。
 */
public class BizException extends RuntimeException {

    /**
     * 错误码
     */
    private final ErrorCode errorCode;

    /**
     * 文案占位符参数（已统一转为字符串）
     */
    private final Object[] args;

    public BizException(ErrorCode errorCode) {
        this(errorCode, new Object[0]);
    }

    private BizException(ErrorCode errorCode, Object[] args) {
        super(formatMessage(errorCode.getMessage(), args));
        this.errorCode = errorCode;
        this.args = normalizeArgs(args);
    }

    /**
     * 创建携带占位符参数的业务异常。参数仅用于替换文案中的 {@code {0}}、{@code {1}} 等占位符，
     * 不可传入整段自定义文案（旧写法 {@code new BizException(errorCode, "自定义中文")} 已不再提供）。
     */
    public static BizException of(ErrorCode errorCode, Object... args) {
        return new BizException(errorCode, args);
    }

    /**
     * 按占位符参数格式化文案；无参数时原样返回，参数统一按 {@link String#valueOf(Object)} 转为字符串。
     */
    public static String formatMessage(String pattern, Object[] args) {
        if (pattern == null || args == null || args.length == 0) {
            return pattern;
        }
        return MessageFormat.format(pattern, normalizeArgs(args));
    }

    public String getCode() {
        return errorCode.getCode();
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public Object[] getArgs() {
        return args.clone();
    }

    private static Object[] normalizeArgs(Object[] args) {
        if (args == null || args.length == 0) {
            return new Object[0];
        }
        Object[] normalized = new Object[args.length];
        for (int i = 0; i < args.length; i++) {
            normalized[i] = String.valueOf(args[i]);
        }
        return normalized;
    }
}
