package com.chenyie7.fox.framework.i18n;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.chenyie7.fox.common.exception.CommonErrorCodeEnum;
import com.chenyie7.fox.common.result.Result;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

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
    void shouldSupportResultReturnType() throws Exception {
        assertTrue(advice.supports(returnTypeOf("result"), JacksonJsonHttpMessageConverter.class));
    }

    @Test
    void shouldNotSupportNonResultReturnType() throws Exception {
        assertFalse(advice.supports(returnTypeOf("text"), JacksonJsonHttpMessageConverter.class));
        assertFalse(advice.supports(returnTypeOf("wrapped"), JacksonJsonHttpMessageConverter.class));
    }

    @Test
    void shouldResolveSuccessMessageInCurrentLocale() throws Exception {
        LocaleContextHolder.setLocale(Locale.ENGLISH);
        Map<String, String> data = Collections.singletonMap("k", "v");
        Result<Map<String, String>> origin = Result.ok(data);

        Object resolved = writeBody(origin, "result");

        Result<?> result = assertInstanceOf(Result.class, resolved);
        assertEquals(CommonErrorCodeEnum.SUCCESS.getCode(), result.getCode());
        assertEquals("Success", result.getMessage());
        assertEquals(data, result.getData());
    }

    @Test
    void shouldResolveSuccessMessageInChineseLocale() throws Exception {
        LocaleContextHolder.setLocale(Locale.SIMPLIFIED_CHINESE);
        Result<String> origin = Result.ok("payload");

        Object resolved = writeBody(origin, "result");

        Result<?> result = assertInstanceOf(Result.class, resolved);
        assertEquals(CommonErrorCodeEnum.SUCCESS.getCode(), result.getCode());
        assertEquals("成功", result.getMessage());
        assertEquals("payload", result.getData());
    }

    @Test
    void shouldKeepFailureResultUnchanged() throws Exception {
        LocaleContextHolder.setLocale(Locale.ENGLISH);
        Result<Void> origin = Result.fail(CommonErrorCodeEnum.BAD_REQUEST);

        Object resolved = writeBody(origin, "result");

        assertSame(origin, resolved);
        assertEquals("请求参数错误", assertInstanceOf(Result.class, resolved).getMessage());
    }

    @Test
    void shouldKeepNonResultBodyUnchanged() throws Exception {
        String body = "plain";

        Object resolved = writeBody(body, "text");

        assertSame(body, resolved);
    }

    private Object writeBody(Object body, String methodName) throws Exception {
        return advice.beforeBodyWrite(body, returnTypeOf(methodName), MediaType.APPLICATION_JSON,
                JacksonJsonHttpMessageConverter.class,
                new ServletServerHttpRequest(new MockHttpServletRequest()),
                new ServletServerHttpResponse(new MockHttpServletResponse()));
    }

    private MethodParameter returnTypeOf(String methodName) throws NoSuchMethodException {
        Method method = TestController.class.getDeclaredMethod(methodName);
        return new MethodParameter(method, -1);
    }

    private static final class TestController {

        public Result<Map<String, String>> result() {
            return null;
        }

        public String text() {
            return null;
        }

        public ResponseEntity<Result<Void>> wrapped() {
            return null;
        }
    }
}
