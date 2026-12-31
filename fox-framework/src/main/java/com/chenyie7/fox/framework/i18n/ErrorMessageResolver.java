package com.chenyie7.fox.framework.i18n;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.ErrorCode;
import java.util.Locale;
import org.springframework.context.MessageSource;
import org.springframework.context.NoSuchMessageException;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

/**
 * 错误消息解析器：按当前请求语言（{@code Accept-Language}）从文案表解析 {@code error.code.<错误码>}，
 * 文案缺失时回落到错误码枚举自带的默认文案，并按占位符参数格式化。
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
        Object[] effectiveArgs = args == null ? new Object[0] : args;
        Locale locale = LocaleContextHolder.getLocale();
        try {
            if (effectiveArgs.length == 0) {
                return messageSource.getMessage(key, null, locale);
            }
            return messageSource.getMessage(key, effectiveArgs, locale);
        } catch (NoSuchMessageException ex) {
            return BizException.formatMessage(defaultMessage, effectiveArgs);
        }
    }
}
