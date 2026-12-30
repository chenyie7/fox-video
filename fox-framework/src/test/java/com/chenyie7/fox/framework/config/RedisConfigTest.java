package com.chenyie7.fox.framework.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import tools.jackson.databind.json.JsonMapper;

/**
 * RedisConfigTest。
 *
 * @author chenyie7
 * @since 2026-12-30
 */
class RedisConfigTest {

    private RedisTemplate<String, Object> redisTemplate;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        JsonMapper.Builder builder = JsonMapper.builder();
        JacksonConfig.configureLongToString(builder);
        RedisConfig redisConfig = new RedisConfig();
        redisTemplate = redisConfig.redisTemplate(mock(RedisConnectionFactory.class), builder.build());
    }

    @Test
    void shouldUseStringSerializerForKeyAndHashKey() {
        assertTrue(redisTemplate.getKeySerializer() instanceof StringRedisSerializer);
        assertTrue(redisTemplate.getHashKeySerializer() instanceof StringRedisSerializer);
    }

    @Test
    void shouldUseSameJsonSerializerForValueAndHashValue() {
        assertNotNull(redisTemplate.getValueSerializer());
        assertSame(redisTemplate.getValueSerializer(), redisTemplate.getHashValueSerializer());
    }

    @Test
    void shouldSerializeStringAsJsonWithoutExtraQuotesAndLongAsNumber() {
        RedisSerializer<Object> serializer = castSerializer(redisTemplate.getValueSerializer());

        assertEquals("[\"a\",\"b\"]", new String(serializer.serialize(List.of("a", "b")),
                StandardCharsets.UTF_8));
        assertEquals("5", new String(serializer.serialize(5L), StandardCharsets.UTF_8));
        assertEquals("{\"id\":5}", new String(serializer.serialize(Map.of("id", 5L)),
                StandardCharsets.UTF_8));
    }

    @Test
    void shouldDeserializeJsonValueBackToObject() {
        RedisSerializer<Object> serializer = castSerializer(redisTemplate.getValueSerializer());

        Object value = serializer.deserialize("[\"a\",\"b\"]".getBytes(StandardCharsets.UTF_8));

        assertEquals(List.of("a", "b"), value);
    }

    @SuppressWarnings("unchecked")
    private static RedisSerializer<Object> castSerializer(RedisSerializer<?> serializer) {
        return (RedisSerializer<Object>) serializer;
    }
}
