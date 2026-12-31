package com.chenyie7.fox.framework.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCodeEnum;
import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.framework.config.JacksonConfig;
import com.chenyie7.fox.framework.i18n.ErrorMessageResolver;
import com.chenyie7.fox.framework.i18n.TestErrorCodeEnum;
import java.util.Locale;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.json.JsonMapper;

/**
 * {@link GlobalExceptionHandler} 单元测试，覆盖错误消息的国际化解析与回落。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("i18n/test-messages");
        messageSource.setDefaultEncoding("UTF-8");
        messageSource.setFallbackToSystemLocale(false);
        handler = new GlobalExceptionHandler(new ErrorMessageResolver(messageSource));
    }

    @AfterEach
    void tearDown() {
        LocaleContextHolder.resetLocaleContext();
    }

    @Test
    void shouldResolveBizExceptionMessageInChineseLocale() {
        LocaleContextHolder.setLocale(Locale.SIMPLIFIED_CHINESE);

        Result<Void> result = handler.handleBizException(
                BizException.of(TestErrorCodeEnum.PART_NOT_UPLOADED, "3"));

        assertEquals(TestErrorCodeEnum.PART_NOT_UPLOADED.getCode(), result.getCode());
        assertEquals("分片 3 尚未上传", result.getMessage());
    }

    @Test
    void shouldResolveBizExceptionMessageInEnglishLocale() {
        LocaleContextHolder.setLocale(Locale.ENGLISH);

        Result<Void> result = handler.handleBizException(
                BizException.of(TestErrorCodeEnum.PART_NOT_UPLOADED, "3"));

        assertEquals(TestErrorCodeEnum.PART_NOT_UPLOADED.getCode(), result.getCode());
        assertEquals("Part 3 not uploaded", result.getMessage());
    }

    @Test
    void shouldFallbackToEnumMessageWhenBizExceptionKeyMissing() {
        LocaleContextHolder.setLocale(Locale.ENGLISH);

        Result<Void> result = handler.handleBizException(
                BizException.of(TestErrorCodeEnum.MISSING_KEY_WITH_ARG, "7"));

        assertEquals(TestErrorCodeEnum.MISSING_KEY_WITH_ARG.getCode(), result.getCode());
        assertEquals("枚举兜底文案 7", result.getMessage());
    }

    @Test
    void shouldResolveCommonErrorCodeMessageFromBundle() {
        LocaleContextHolder.setLocale(Locale.SIMPLIFIED_CHINESE);

        Result<Void> result = handler.handleException(new RuntimeException("boom"));

        assertEquals(CommonErrorCodeEnum.INTERNAL_ERROR.getCode(), result.getCode());
        assertEquals("系统内部错误(TEST)", result.getMessage());
    }

    @Test
    void shouldResolveCommonErrorCodeMessageInEnglishLocale() {
        LocaleContextHolder.setLocale(Locale.ENGLISH);

        Result<Void> result = handler.handleException(new RuntimeException("boom"));

        assertEquals(CommonErrorCodeEnum.INTERNAL_ERROR.getCode(), result.getCode());
        assertEquals("Internal error (TEST)", result.getMessage());
    }

    @Test
    void shouldResolveMessageByAcceptLanguageHeader() throws Exception {
        MockMvc mockMvc = buildMockMvc();

        mockMvc.perform(get("/test/biz-error").header("Accept-Language", "en-US"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(TestErrorCodeEnum.PART_NOT_UPLOADED.getCode()))
                .andExpect(jsonPath("$.message").value("Part 3 not uploaded"));

        mockMvc.perform(get("/test/biz-error").header("Accept-Language", "zh-CN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(TestErrorCodeEnum.PART_NOT_UPLOADED.getCode()))
                .andExpect(jsonPath("$.message").value("分片 3 尚未上传"));
    }

    private MockMvc buildMockMvc() {
        JsonMapper.Builder builder = JsonMapper.builder();
        JacksonConfig.configureLongToString(builder);
        return MockMvcBuilders.standaloneSetup(new TestController())
                .setControllerAdvice(handler)
                .setMessageConverters(new JacksonJsonHttpMessageConverter(builder))
                .build();
    }

    @RestController
    static class TestController {

        @GetMapping("/test/biz-error")
        public Result<Void> bizError() {
            throw BizException.of(TestErrorCodeEnum.PART_NOT_UPLOADED, "3");
        }
    }
}
