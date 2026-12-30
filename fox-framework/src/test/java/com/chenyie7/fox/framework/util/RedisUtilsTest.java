package com.chenyie7.fox.framework.util;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.data.redis.serializer.RedisSerializer;
import tools.jackson.databind.json.JsonMapper;

/**
 * RedisUtilsTest。
 *
 * @author chenyie7
 * @since 2026-12-30
 */
@ExtendWith(MockitoExtension.class)
class RedisUtilsTest {

    private static final String KEY = "fox:test:key";

    private static final RedisScript<Long> LONG_SCRIPT = new DefaultRedisScript<>("return 2", Long.class);

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOperations;

    @Mock
    private HashOperations<String, Object, Object> hashOperations;

    @Mock
    private SetOperations<String, Object> setOperations;

    private RedisUtils redisUtils;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        JsonUtils.init(JsonMapper.builder().build());
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        lenient().when(redisTemplate.opsForSet()).thenReturn(setOperations);
        redisUtils = new RedisUtils(redisTemplate);
    }

    @AfterEach
    void tearDown() {
        JsonUtils.reset();
    }

    @Test
    void shouldSetValue() {
        redisUtils.set(KEY, "value");

        verify(valueOperations).set(KEY, "value");
    }

    @Test
    void shouldSetValueWithTtl() {
        Duration ttl = Duration.ofMinutes(5);

        redisUtils.set(KEY, 5L, ttl);

        verify(valueOperations).set(KEY, 5L, ttl);
    }

    @Test
    void shouldGetRawValue() {
        when(valueOperations.get(KEY)).thenReturn("value");

        assertEquals("value", redisUtils.get(KEY));
    }

    @Test
    void shouldGetValueAsGivenTypeWhenAlreadyInstance() {
        when(valueOperations.get(KEY)).thenReturn("5");

        String value = redisUtils.get(KEY, String.class);

        assertEquals("5", value);
    }

    @Test
    void shouldConvertValueWhenTargetTypeDiffers() {
        when(valueOperations.get(KEY)).thenReturn(5);

        Long value = redisUtils.get(KEY, Long.class);

        assertEquals(5L, value);
    }

    @Test
    void shouldReturnNullWhenGettingMissingKey() {
        when(valueOperations.get(KEY)).thenReturn(null);

        assertNull(redisUtils.get(KEY));
        assertNull(redisUtils.get(KEY, Long.class));
    }

    @Test
    void shouldSetValueIfAbsent() {
        when(valueOperations.setIfAbsent(KEY, "value")).thenReturn(Boolean.TRUE);

        assertTrue(redisUtils.setIfAbsent(KEY, "value"));
        verify(valueOperations).setIfAbsent(KEY, "value");
    }

    @Test
    void shouldSetValueIfAbsentWithTtl() {
        Duration ttl = Duration.ofMinutes(1);
        when(valueOperations.setIfAbsent(KEY, "value", ttl)).thenReturn(Boolean.FALSE);

        assertFalse(redisUtils.setIfAbsent(KEY, "value", ttl));
        verify(valueOperations).setIfAbsent(KEY, "value", ttl);
    }

    @Test
    void shouldDeleteKey() {
        when(redisTemplate.delete(KEY)).thenReturn(Boolean.TRUE);

        assertTrue(redisUtils.delete(KEY));
        verify(redisTemplate).delete(KEY);
    }

    @Test
    void shouldCheckKeyExistence() {
        when(redisTemplate.hasKey(KEY)).thenReturn(Boolean.TRUE);

        assertTrue(redisUtils.hasKey(KEY));
        verify(redisTemplate).hasKey(KEY);
    }

    @Test
    void shouldPutHashField() {
        redisUtils.putHash(KEY, "field", "value");

        verify(hashOperations).put(KEY, "field", "value");
    }

    @Test
    void shouldPutHashFieldsAndExpireWhenTtlGiven() {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("roles", List.of("admin"));
        Duration ttl = Duration.ofMinutes(30);

        redisUtils.putHash(KEY, values, ttl);

        verify(hashOperations).putAll(KEY, values);
        verify(redisTemplate).expire(KEY, ttl);
    }

    @Test
    void shouldDeleteHashWhenExpireFails() {
        Map<String, Object> values = Map.of("roles", List.of("admin"));
        Duration ttl = Duration.ofMinutes(30);
        when(redisTemplate.expire(KEY, ttl)).thenThrow(new IllegalStateException("expire failed"));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> redisUtils.putHash(KEY, values, ttl));

        assertEquals("expire failed", ex.getMessage());
        verify(hashOperations).putAll(KEY, values);
        verify(redisTemplate).delete(KEY);
    }

    @Test
    void shouldPutHashFieldsWithoutExpireWhenTtlNull() {
        Map<String, Object> values = Map.of("field", "value");

        redisUtils.putHash(KEY, values, null);

        verify(hashOperations).putAll(KEY, values);
        verify(redisTemplate, org.mockito.Mockito.never()).expire(eq(KEY), any(Duration.class));
    }

    @Test
    void shouldGetHashEntriesWithStringKeys() {
        Map<Object, Object> entries = new LinkedHashMap<>();
        entries.put("roles", List.of("admin"));
        entries.put("perms", List.of("account:list"));
        when(hashOperations.entries(KEY)).thenReturn(entries);

        Map<String, Object> result = redisUtils.getHash(KEY);

        assertEquals(List.of("admin"), result.get("roles"));
        assertEquals(List.of("account:list"), result.get("perms"));
    }

    @Test
    void shouldReturnEmptyHashWhenMissing() {
        when(hashOperations.entries(KEY)).thenReturn(null);

        assertTrue(redisUtils.getHash(KEY).isEmpty());
    }

    @Test
    void shouldGetHashFieldWithConversion() {
        when(hashOperations.get(KEY, "count")).thenReturn(5);

        Long value = redisUtils.getHash(KEY, "count", Long.class);

        assertEquals(5L, value);
    }

    @Test
    void shouldGetHashFieldRawAndReturnNullWhenMissing() {
        when(hashOperations.get(KEY, "field")).thenReturn("value");

        assertEquals("value", redisUtils.getHash(KEY, "field"));
        assertNull(redisUtils.getHash(KEY, "missing", String.class));
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void shouldExecuteScriptWithStringArgumentsAndLongResultSerializer() {
        List<String> keys = List.of(KEY);
        when(redisTemplate.execute(eq(LONG_SCRIPT), ArgumentMatchers.<RedisSerializer<?>>any(),
                ArgumentMatchers.<RedisSerializer<Long>>any(), eq(keys), any(Object[].class)))
                .thenReturn(2L);

        Long result = redisUtils.execute(LONG_SCRIPT, keys, "123456", 30);

        assertEquals(2L, result);
        ArgumentCaptor<RedisSerializer> argsCaptor = ArgumentCaptor.forClass(RedisSerializer.class);
        ArgumentCaptor<RedisSerializer> resultCaptor = ArgumentCaptor.forClass(RedisSerializer.class);
        verify(redisTemplate).execute(eq(LONG_SCRIPT), argsCaptor.capture(), resultCaptor.capture(),
                eq(keys), any(Object[].class));
        assertArrayEquals("123456".getBytes(StandardCharsets.UTF_8),
                argsCaptor.getValue().serialize("123456"));
        assertEquals(2L, resultCaptor.getValue().deserialize("2".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void shouldUseStringResultSerializerForStringScript() {
        RedisScript<String> script = new DefaultRedisScript<>("return 'ok'", String.class);

        redisUtils.execute(script, List.of(KEY));

        ArgumentCaptor<RedisSerializer> resultCaptor = ArgumentCaptor.forClass(RedisSerializer.class);
        verify(redisTemplate).execute(eq(script), ArgumentMatchers.<RedisSerializer<?>>any(),
                resultCaptor.capture(), eq(List.of(KEY)));
        assertEquals("ok", resultCaptor.getValue().deserialize("ok".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void shouldExecuteScriptWithoutArguments() {
        RedisScript<Long> script = new DefaultRedisScript<>("return 1", Long.class);
        when(redisTemplate.execute(eq(script), ArgumentMatchers.<RedisSerializer<?>>any(),
                ArgumentMatchers.<RedisSerializer<Long>>any(), eq(List.of(KEY)))).thenReturn(1L);

        assertEquals(1L, redisUtils.execute(script, List.of(KEY)));
    }

    @Test
    void shouldManageSetMembers() {
        when(setOperations.add(KEY, 1L, 2L)).thenReturn(2L);
        when(setOperations.remove(KEY, 1L)).thenReturn(1L);
        when(setOperations.isMember(KEY, 1L)).thenReturn(Boolean.TRUE);
        Map<Object, Boolean> batch = Map.of(1L, Boolean.TRUE, 2L, Boolean.FALSE);
        when(setOperations.isMember(eq(KEY), any(Object[].class))).thenReturn(batch);

        assertEquals(2L, redisUtils.addToSet(KEY, 1L, 2L));
        assertEquals(1L, redisUtils.removeFromSet(KEY, 1L));
        assertTrue(redisUtils.isMember(KEY, 1L));
        Collection<Long> targets = Arrays.asList(1L, 2L);
        assertEquals(batch, redisUtils.isMemberBatch(KEY, targets));
    }
}
