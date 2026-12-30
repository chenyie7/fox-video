package com.chenyie7.fox.framework.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.ser.jdk.NumberSerializers;

/**
 * Redis 配置：{@link RedisTemplate} 统一使用 String key 与 JSON value 序列化，
 * value 序列化复用 Boot 的 {@link JsonMapper}。
 *
 * @author chenyie7
 * @since 2026-12-30
 */
@Configuration
public class RedisConfig {

    /**
     * 覆盖 Boot 默认的 RedisTemplate，供 {@code RedisUtils} 以及需要对象缓存的组件使用。
     */
    @Bean(name = "redisTemplate")
    @Primary
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory,
                                                       JsonMapper jsonMapper) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        StringRedisSerializer stringSerializer = new StringRedisSerializer();
        template.setKeySerializer(stringSerializer);
        template.setHashKeySerializer(stringSerializer);
        RedisSerializer<Object> valueSerializer = jsonValueSerializer(jsonMapper);
        template.setValueSerializer(valueSerializer);
        template.setHashValueSerializer(valueSerializer);
        template.afterPropertiesSet();
        return template;
    }

    /**
     * 基于 Boot 的 JsonMapper 构建 JSON value 序列化器。
     * Redis 内部存储保留 Long 为数字，避免 Lua 的 incrby 等数值命令读到带引号字符串。
     */
    public static RedisSerializer<Object> jsonValueSerializer(JsonMapper jsonMapper) {
        SimpleModule numericLongModule = new SimpleModule("fox-redis-long-to-number");
        numericLongModule.addSerializer(Long.class, new NumberSerializers.LongSerializer(Long.class));
        JsonMapper redisMapper = jsonMapper.rebuild()
                .addModule(numericLongModule)
                .build();
        return new GenericJacksonJsonRedisSerializer(redisMapper);
    }
}
