package com.chenyie7.fox.framework.i18n;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.ErrorCode;
import java.util.Locale;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

/**
 * 错误消息解析器：按当前请求语言（{@code Accept-Language}）从文案表解析 {@code error.code.<错误码>}，
 * 文案缺失时回落到错误码枚举自带的默认文案，并按占位符参数格式化。
 * <p>
 * 占位符按 {@link java.text.MessageFormat} 规则解析，文案中若需输出单引号应写作 {@code ''}；
 * 参数统一转为字符串后再代入，避免数字千分位等本地化格式差异。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
@Component
public class ErrorMessageResolver {

    /**
     * 错误码文案 key 前缀。
     */
    public static final String KEY_PREFIX = "error.code.";

    /**
     * 文案源
     */
    private final MessageSource messageSource;

    public ErrorMessageResolver(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    /**
     * 按错误码解析文案。
     */
    public String resolve(ErrorCode errorCode, Object... args) {
        return resolve(errorCode.getCode(), errorCode.getMessage(), args);
    }

    /**
     * 按错误码字符串解析文案，文案表缺失时使用默认文案。
     */
    public String resolve(String code, String defaultMessage, Object... args) {
        String key = KEY_PREFIX + code;
        Object[] effectiveArgs = normalizeArgs(args);
        Locale locale = LocaleContextHolder.getLocale();
        String message = messageSource.getMessage(key,
                effectiveArgs.length == 0 ? null : effectiveArgs, null, locale);
        if (message != null) {
            return message;
        }
        return BizException.formatMessage(defaultMessage, effectiveArgs);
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
