package com.chenyie7.fox.framework.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJacksonJsonRedisSerializer;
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

    @Test
    void shouldRoundTripLongAndIntegerAsNumbers() {
        RedisSerializer<Object> serializer = castSerializer(redisTemplate.getValueSerializer());
        GenericJacksonJsonRedisSerializer typedSerializer =
                (GenericJacksonJsonRedisSerializer) redisTemplate.getValueSerializer();

        assertEquals("5", new String(serializer.serialize(5L), StandardCharsets.UTF_8));
        assertEquals("5", new String(serializer.serialize(5), StandardCharsets.UTF_8));
        Object restored = serializer.deserialize("5".getBytes(StandardCharsets.UTF_8));
        assertTrue(restored instanceof Integer);
        assertEquals(5, restored);
        assertEquals(5, typedSerializer.deserialize("5".getBytes(StandardCharsets.UTF_8), Integer.class));
        assertEquals(5L, typedSerializer.deserialize("5".getBytes(StandardCharsets.UTF_8), Long.class));
    }

    @Test
    void shouldRoundTripMapAndPojo() {
        RedisSerializer<Object> serializer = castSerializer(redisTemplate.getValueSerializer());
        Map<String, Object> sourceMap = new LinkedHashMap<>();
        sourceMap.put("id", 5L);
        sourceMap.put("name", "fox");

        byte[] mapBytes = serializer.serialize(sourceMap);
        assertEquals("{\"id\":5,\"name\":\"fox\"}", new String(mapBytes, StandardCharsets.UTF_8));
        Map<?, ?> restoredMap = (Map<?, ?>) serializer.deserialize(mapBytes);
        assertEquals(5L, ((Number) restoredMap.get("id")).longValue());
        assertEquals("fox", restoredMap.get("name"));

        SampleValue sourcePojo = new SampleValue(5L, "fox");
        byte[] pojoBytes = serializer.serialize(sourcePojo);
        assertEquals("{\"id\":5,\"name\":\"fox\"}", new String(pojoBytes, StandardCharsets.UTF_8));
        GenericJacksonJsonRedisSerializer typedSerializer =
                (GenericJacksonJsonRedisSerializer) redisTemplate.getValueSerializer();
        SampleValue restoredPojo = typedSerializer.deserialize(pojoBytes, SampleValue.class);
        assertEquals(5L, restoredPojo.getId());
        assertEquals("fox", restoredPojo.getName());
    }

    @Test
    void shouldReadLegacyStringCachedValue() {
        RedisSerializer<Object> serializer = castSerializer(redisTemplate.getValueSerializer());

        Object rawJsonArray = serializer.deserialize("[\"super_admin\"]".getBytes(StandardCharsets.UTF_8));
        Object quotedJsonString = serializer.deserialize(
                "\"[\\\"super_admin\\\"]\"".getBytes(StandardCharsets.UTF_8));

        assertEquals(List.of("super_admin"), rawJsonArray);
        assertEquals("[\"super_admin\"]", quotedJsonString);
    }

    @SuppressWarnings("unchecked")
    private static RedisSerializer<Object> castSerializer(RedisSerializer<?> serializer) {
        return (RedisSerializer<Object>) serializer;
    }

    static class SampleValue {

        private long id;

        private String name;

        SampleValue() {
        }

        SampleValue(long id, String name) {
            this.id = id;
            this.name = name;
        }

        public long getId() {
            return id;
        }

        public void setId(long id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }
}
