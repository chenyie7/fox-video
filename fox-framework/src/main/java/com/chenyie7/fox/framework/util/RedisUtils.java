package com.chenyie7.fox.framework.util;

import java.time.Duration;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.data.redis.serializer.GenericToStringSerializer;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.stereotype.Component;

/**
 * Redis 统一访问入口：业务模块通过本工具访问缓存、Hash、Set 与 Lua 脚本，
 * 不再直接注入 {@code RedisTemplate} / {@code StringRedisTemplate}。
 * <p>
 * Redis 异常原样抛出，由调用方按业务需求决定降级或失败策略；所有可选操作均支持指定 TTL。
 *
 * @author chenyie7
 * @since 2026-12-30
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisUtils {

    private static final RedisSerializer<String> STRING_SERIALIZER = RedisSerializer.string();

    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * 写入缓存。
     */
    public void set(String key, Object value) {
        redisTemplate.opsForValue().set(key, value);
    }

    /**
     * 写入缓存并设置过期时间。
     */
    public void set(String key, Object value, Duration ttl) {
        redisTemplate.opsForValue().set(key, value, ttl);
    }

    /**
     * 读取缓存，返回序列化后的原始对象。
     */
    public Object get(String key) {
        return redisTemplate.opsForValue().get(key);
    }

    /**
     * 读取缓存并转换为指定类型。
     */
    public <T> T get(String key, Class<T> type) {
        Object value = redisTemplate.opsForValue().get(key);
        if (value == null) {
            return null;
        }
        if (type.isInstance(value)) {
            return type.cast(value);
        }
        return JsonUtils.convert(value, type);
    }

    /**
     * 仅当 key 不存在时写入缓存。
     */
    public Boolean setIfAbsent(String key, Object value) {
        return redisTemplate.opsForValue().setIfAbsent(key, value);
    }

    /**
     * 仅当 key 不存在时写入缓存并设置过期时间。
     */
    public Boolean setIfAbsent(String key, Object value, Duration ttl) {
        return redisTemplate.opsForValue().setIfAbsent(key, value, ttl);
    }

    /**
     * 删除缓存。
     */
    public Boolean delete(String key) {
        return redisTemplate.delete(key);
    }

    /**
     * 判断 key 是否存在。
     */
    public Boolean hasKey(String key) {
        return redisTemplate.hasKey(key);
    }

    /**
     * 写入 Hash 单个字段。
     */
    public void putHash(String key, String field, Object value) {
        redisTemplate.opsForHash().put(key, field, value);
    }

    /**
     * 批量写入 Hash 字段。
     */
    public void putHash(String key, Map<String, ?> values) {
        HashOperations<String, Object, Object> hashOperations = redisTemplate.opsForHash();
        hashOperations.putAll(key, values);
    }

    /**
     * 批量写入 Hash 字段并设置过期时间。
     * <p>
     * putAll 与 expire 非原子操作；若 expire 失败会删除刚写入的 Hash，避免留下永不过期的 key，并抛出原异常。
     */
    public void putHash(String key, Map<String, ?> values, Duration ttl) {
        putHash(key, values);
        if (ttl == null) {
            return;
        }
        try {
            redisTemplate.expire(key, ttl);
        } catch (RuntimeException ex) {
            log.error("设置 Hash 过期时间失败，删除 key 避免永不过期, key={}, ttl={}", key, ttl, ex);
            try {
                redisTemplate.delete(key);
            } catch (RuntimeException deleteEx) {
                log.error("删除无过期时间 Hash 失败, key={}", key, deleteEx);
                ex.addSuppressed(deleteEx);
            }
            throw ex;
        }
    }

    /**
     * 读取整个 Hash。
     */
    public Map<String, Object> getHash(String key) {
        HashOperations<String, Object, Object> hashOperations = redisTemplate.opsForHash();
        Map<Object, Object> entries = hashOperations.entries(key);
        if (entries == null || entries.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, Object> result = new LinkedHashMap<>(entries.size());
        for (Map.Entry<Object, Object> entry : entries.entrySet()) {
            result.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        return result;
    }

    /**
     * 读取 Hash 单个字段。
     */
    public Object getHash(String key, String field) {
        return redisTemplate.opsForHash().get(key, field);
    }

    /**
     * 读取 Hash 单个字段并转换为指定类型。
     */
    public <T> T getHash(String key, String field, Class<T> type) {
        Object value = getHash(key, field);
        if (value == null) {
            return null;
        }
        if (type.isInstance(value)) {
            return type.cast(value);
        }
        return JsonUtils.convert(value, type);
    }

    /**
     * 执行 Lua 脚本；key 与参数按字符串传递，结果按脚本声明类型反序列化。
     * <p>
     * 结果类型支持：{@code null} / {@code Object} / {@code String} 按字符串处理；
     * {@code Long} / {@code Integer} / {@code Boolean} 按字符串转换；
     * 其他结果类型回退到 RedisTemplate 的 JSON value 序列化器，需可由 RedisConfig 的 JsonMapper 反序列化。
     */
    public <T> T execute(RedisScript<T> script, List<String> keys, Object... args) {
        return redisTemplate.execute(script, STRING_SERIALIZER, resultSerializer(script.getResultType()),
                keys, args);
    }

    /**
     * 向 Set 添加成员。
     */
    public Long addToSet(String key, Object... values) {
        SetOperations<String, Object> setOperations = redisTemplate.opsForSet();
        return setOperations.add(key, values);
    }

    /**
     * 从 Set 移除成员。
     */
    public Long removeFromSet(String key, Object... values) {
        SetOperations<String, Object> setOperations = redisTemplate.opsForSet();
        return setOperations.remove(key, values);
    }

    /**
     * 判断成员是否在 Set 中。
     */
    public Boolean isMember(String key, Object value) {
        SetOperations<String, Object> setOperations = redisTemplate.opsForSet();
        return setOperations.isMember(key, value);
    }

    /**
     * 批量判断成员是否在 Set 中，返回结果以传入的成员对象为 key。
     */
    public Map<Object, Boolean> isMemberBatch(String key, Collection<?> values) {
        SetOperations<String, Object> setOperations = redisTemplate.opsForSet();
        return setOperations.isMember(key, values.toArray());
    }

    /**
     * 构建 Lua 脚本结果反序列化器：String/Object 使用字符串序列化器，Long/Integer/Boolean 使用字符串转换，
     * 其他类型兜底使用 RedisTemplate 的 JSON value 序列化器。
     */
    @SuppressWarnings("unchecked")
    private <T> RedisSerializer<T> resultSerializer(Class<T> resultType) {
        if (resultType == null || resultType == Object.class || resultType == String.class) {
            return (RedisSerializer<T>) STRING_SERIALIZER;
        }
        if (resultType == Long.class) {
            return (RedisSerializer<T>) new GenericToStringSerializer<>(Long.class);
        }
        if (resultType == Integer.class) {
            return (RedisSerializer<T>) new GenericToStringSerializer<>(Integer.class);
        }
        if (resultType == Boolean.class) {
            return (RedisSerializer<T>) new GenericToStringSerializer<>(Boolean.class);
        }
        return (RedisSerializer<T>) redisTemplate.getValueSerializer();
    }
}
