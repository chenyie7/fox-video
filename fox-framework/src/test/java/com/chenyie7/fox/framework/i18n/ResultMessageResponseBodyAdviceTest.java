package com.chenyie7.fox.framework.i18n;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.chenyie7.fox.common.exception.CommonErrorCodeEnum;
import com.chenyie7.fox.common.result.Result;
import java.util.Collections;
import java.util.Locale;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.context.support.ResourceBundleMessageSource;

/**
 * {@link ResultMessageResponseBodyAdvice} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
class ResultMessageResponseBodyAdviceTest {

    private ResultMessageResponseBodyAdvice advice;

    @BeforeEach
    void setUp() {
        ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("i18n/test-messages");
        messageSource.setDefaultEncoding("UTF-8");
        messageSource.setFallbackToSystemLocale(false);
        advice = new ResultMessageResponseBodyAdvice(new ErrorMessageResolver(messageSource));
    }

    @AfterEach
    void tearDown() {
        LocaleContextHolder.resetLocaleContext();
    }

    @Test
    void shouldResolveSuccessMessageInCurrentLocale() {
        LocaleContextHolder.setLocale(Locale.ENGLISH);
        Result<?> origin = Result.ok(Collections.singletonMap("k", "v"));

        Object resolved = advice.beforeBodyWrite(origin, null, null, null, null, null);

        assertTrue(resolved instanceof Result);
        Result<?> result = (Result<?>) resolved;
        assertEquals(CommonErrorCodeEnum.SUCCESS.getCode(), result.getCode());
        assertEquals("Success", result.getMessage());
        assertEquals(Collections.singletonMap("k", "v"), result.getData());
    }

    @Test
    void shouldResolveSuccessMessageInChineseLocale() {
        LocaleContextHolder.setLocale(Locale.SIMPLIFIED_CHINESE);
        Result<?> origin = Result.ok();

        Object resolved = advice.beforeBodyWrite(origin, null, null, null, null, null);

        assertEquals("成功", ((Result<?>) resolved).getMessage());
    }

    @Test
    void shouldKeepFailureResultUnchanged() {
        LocaleContextHolder.setLocale(Locale.ENGLISH);
        Result<Void> origin = Result.fail(CommonErrorCodeEnum.BAD_REQUEST);

        Object resolved = advice.beforeBodyWrite(origin, null, null, null, null, null);

        assertSame(origin, resolved);
        assertEquals("请求参数错误", ((Result<?>) resolved).getMessage());
    }

    @Test
    void shouldKeepNonResultBodyUnchanged() {
        String body = "plain";

        Object resolved = advice.beforeBodyWrite(body, null, null, null, null, null);

        assertSame(body, resolved);
    }
}
