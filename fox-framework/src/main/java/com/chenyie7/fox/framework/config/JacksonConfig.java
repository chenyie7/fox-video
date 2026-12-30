package com.chenyie7.fox.framework.config;

import com.chenyie7.fox.framework.util.JsonUtils;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.ser.std.ToStringSerializer;

/**
 * Jackson 序列化配置：Long 类型的 ID 统一输出为字符串，避免前端 JavaScript 丢失大整数精度。
 *
 * @author chenyie7
 * @since 2026-12-26
 */
@Configuration
public class JacksonConfig {

    /**
     * 注册 Long 转字符串序列化器。仅处理包装类型 Long（主键、外键及关联 ID），
     * 基本类型 long 的统计字段保持数字输出。
     */
    @Bean
    public JsonMapperBuilderCustomizer longToStringJsonMapperBuilderCustomizer() {
        return JacksonConfig::configureLongToString;
    }

    /**
     * 将 Boot 自动配置的 {@link JsonMapper} 注入 {@link JsonUtils}，保证工具类在业务 Bean 使用前完成初始化。
     */
    @Bean(JsonUtils.INITIALIZER_BEAN_NAME)
    public InitializingBean jsonUtilsInitializer(JsonMapper jsonMapper) {
        return () -> JsonUtils.init(jsonMapper);
    }

    /**
     * 向 JsonMapper 构建器注册 Long 转字符串序列化器，供测试复用。
     */
    public static void configureLongToString(JsonMapper.Builder builder) {
        SimpleModule module = new SimpleModule("fox-long-to-string");
        module.addSerializer(Long.class, ToStringSerializer.instance);
        builder.addModule(module);
    }
}
