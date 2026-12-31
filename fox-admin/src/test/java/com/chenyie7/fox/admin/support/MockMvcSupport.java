package com.chenyie7.fox.admin.support;

import com.chenyie7.fox.framework.config.JacksonConfig;
import com.chenyie7.fox.framework.exception.GlobalExceptionHandler;
import com.chenyie7.fox.framework.i18n.ErrorMessageResolver;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

/**
 * 管理端 Controller 测试的 MockMvc 构建工具，复用线上 Jackson 序列化配置。
 *
 * @author chenyie7
 * @since 2026-12-26
 */
public final class MockMvcSupport {

    private MockMvcSupport() {
    }

    public static GlobalExceptionHandler exceptionHandler() {
        ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("i18n/messages");
        messageSource.setDefaultEncoding("UTF-8");
        messageSource.setFallbackToSystemLocale(false);
        return new GlobalExceptionHandler(new ErrorMessageResolver(messageSource));
    }

    public static MockMvc build(Object... controllers) {
        JsonMapper.Builder builder = JsonMapper.builder();
        JacksonConfig.configureLongToString(builder);
        return MockMvcBuilders.standaloneSetup(controllers)
                .setControllerAdvice(exceptionHandler())
                .setMessageConverters(new JacksonJsonHttpMessageConverter(builder))
                .build();
    }
}
