package com.chenyie7.fox.admin.controller;

import com.chenyie7.fox.framework.config.JacksonConfig;
import com.chenyie7.fox.framework.exception.GlobalExceptionHandler;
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
final class AdminMockMvcSupport {

    private AdminMockMvcSupport() {
    }

    static MockMvc build(Object... controllers) {
        JsonMapper.Builder builder = JsonMapper.builder();
        JacksonConfig.configureLongToString(builder);
        return MockMvcBuilders.standaloneSetup(controllers)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new JacksonJsonHttpMessageConverter(builder))
                .build();
    }
}
