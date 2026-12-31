package com.chenyie7.fox.framework.i18n;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.framework.config.JacksonConfig;
import com.chenyie7.fox.framework.exception.GlobalExceptionHandler;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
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
 * 成功响应与业务异常响应在 Spring MVC 链路中的国际化解析测试。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
class ResultMessageResponseBodyAdviceMvcTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("i18n/test-messages");
        messageSource.setDefaultEncoding("UTF-8");
        messageSource.setFallbackToSystemLocale(false);
        ErrorMessageResolver resolver = new ErrorMessageResolver(messageSource);
        JsonMapper.Builder builder = JsonMapper.builder();
        JacksonConfig.configureLongToString(builder);
        mockMvc = MockMvcBuilders.standaloneSetup(new TestController())
                .setControllerAdvice(new GlobalExceptionHandler(resolver),
                        new ResultMessageResponseBodyAdvice(resolver))
                .setMessageConverters(new JacksonJsonHttpMessageConverter(builder))
                .build();
    }

    @AfterEach
    void tearDown() {
        LocaleContextHolder.resetLocaleContext();
    }

    @Test
    void shouldResolveSuccessMessageInEnglishWhenAcceptLanguageIsEnglish() throws Exception {
        mockMvc.perform(get("/test/success").header("Accept-Language", "en-US"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.message").value("Success"))
                .andExpect(jsonPath("$.data.key").value("value"));
    }

    @Test
    void shouldResolveSuccessMessageInChineseWhenAcceptLanguageIsChinese() throws Exception {
        mockMvc.perform(get("/test/success").header("Accept-Language", "zh-CN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.message").value("成功"))
                .andExpect(jsonPath("$.data.key").value("value"));
    }

    @Test
    void shouldResolveSuccessMessageInDefaultChineseWhenAcceptLanguageAbsent() throws Exception {
        mockMvc.perform(get("/test/success").locale(Locale.SIMPLIFIED_CHINESE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.message").value("成功"))
                .andExpect(jsonPath("$.data.key").value("value"));
    }

    @Test
    void shouldResolveBizExceptionMessageWithoutBeingOverriddenBySuccessAdvice() throws Exception {
        mockMvc.perform(get("/test/biz-error").header("Accept-Language", "en-US"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(TestErrorCodeEnum.PART_NOT_UPLOADED.getCode()))
                .andExpect(jsonPath("$.message").value("Part 3 not uploaded"));
    }

    @RestController
    static class TestController {

        @GetMapping("/test/success")
        public Result<Map<String, String>> success() {
            return Result.ok(Collections.singletonMap("key", "value"));
        }

        @GetMapping("/test/biz-error")
        public Result<Void> bizError() {
            throw BizException.of(TestErrorCodeEnum.PART_NOT_UPLOADED, "3");
        }
    }
}
