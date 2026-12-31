package com.chenyie7.fox.framework.i18n;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Locale;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.context.support.ResourceBundleMessageSource;

/**
 * {@link ErrorMessageResolver} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
class ErrorMessageResolverTest {

    private ErrorMessageResolver resolver;

    @BeforeEach
    void setUp() {
        ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("i18n/test-messages");
        messageSource.setDefaultEncoding("UTF-8");
        messageSource.setFallbackToSystemLocale(false);
        resolver = new ErrorMessageResolver(messageSource);
    }

    @AfterEach
    void tearDown() {
        LocaleContextHolder.resetLocaleContext();
    }

    @Test
    void shouldResolveDefaultChineseMessageWithPlaceholderArgs() {
        LocaleContextHolder.setLocale(Locale.SIMPLIFIED_CHINESE);

        String message = resolver.resolve(TestErrorCodeEnum.PART_NOT_UPLOADED, "3");

        assertEquals("分片 3 尚未上传", message);
    }

    @Test
    void shouldResolveEnglishMessageWhenLocaleIsEnglish() {
        LocaleContextHolder.setLocale(Locale.ENGLISH);

        String message = resolver.resolve(TestErrorCodeEnum.PART_NOT_UPLOADED, "3");

        assertEquals("Part 3 not uploaded", message);
    }

    @Test
    void shouldFormatMultiplePlaceholderArgs() {
        LocaleContextHolder.setLocale(Locale.ENGLISH);

        String message = resolver.resolve(TestErrorCodeEnum.MULTI_ARGS, "A", "B");

        assertEquals("Args A and B", message);
    }

    @Test
    void shouldResolveMessageWithoutPlaceholderArgs() {
        LocaleContextHolder.setLocale(Locale.SIMPLIFIED_CHINESE);

        String message = resolver.resolve(TestErrorCodeEnum.DEFAULT_MESSAGE);

        assertEquals("无占位默认文案", message);
    }

    @Test
    void shouldFallbackToEnumMessageWhenKeyMissing() {
        LocaleContextHolder.setLocale(Locale.ENGLISH);

        String message = resolver.resolve(TestErrorCodeEnum.MISSING_KEY);

        assertEquals("枚举兜底文案", message);
    }

    @Test
    void shouldFormatFallbackEnumMessageWithArgsWhenKeyMissing() {
        LocaleContextHolder.setLocale(Locale.ENGLISH);

        String message = resolver.resolve(TestErrorCodeEnum.MISSING_KEY_WITH_ARG, "7");

        assertEquals("枚举兜底文案 7", message);
    }

    @Test
    void shouldFallbackToBaseMessagesWhenLocaleFileMissing() {
        LocaleContextHolder.setLocale(Locale.FRENCH);

        String message = resolver.resolve(TestErrorCodeEnum.DEFAULT_MESSAGE);

        assertEquals("无占位默认文案", message);
    }

    @Test
    void shouldResolveMessageWhenArgsIsNull() {
        LocaleContextHolder.setLocale(Locale.SIMPLIFIED_CHINESE);

        String message = resolver.resolve(TestErrorCodeEnum.DEFAULT_MESSAGE, (Object[]) null);

        assertEquals("无占位默认文案", message);
    }

    @Test
    void shouldRenderNumericArgsAsPlainStrings() {
        LocaleContextHolder.setLocale(Locale.ENGLISH);

        String message = resolver.resolve(TestErrorCodeEnum.MULTI_ARGS, 1000, 2L);

        assertEquals("Args 1000 and 2", message);
    }

    @Test
    void shouldFallbackToGivenDefaultMessageWhenResolvingByCode() {
        LocaleContextHolder.setLocale(Locale.SIMPLIFIED_CHINESE);

        String message = resolver.resolve("T88888", "自定义兜底 {0}", "5");

        assertEquals("自定义兜底 5", message);
    }
}
