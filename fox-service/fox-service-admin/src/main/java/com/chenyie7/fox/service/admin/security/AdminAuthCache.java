package com.chenyie7.fox.service.admin.security;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * 管理员鉴权结果缓存：Redis Hash，key 为 fox:admin:auth:{adminId}，TTL 30 分钟。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminAuthCache {

    public static final Duration TTL = Duration.ofMinutes(30);

    public static final String KEY_PREFIX = "fox:admin:auth:";

    private static final String FIELD_ROLES = "roles";

    private static final String FIELD_PERMS = "perms";

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<List<String>>() {
    };

    private final StringRedisTemplate redisTemplate;

    /**
     * 读取缓存快照；不存在、字段不完整或内容非法时返回 null。
     */
    public AdminAuthSnapshot get(Long adminId) {
        Map<Object, Object> entries = redisTemplate.opsForHash().entries(key(adminId));
        if (entries == null || !entries.containsKey(FIELD_ROLES) || !entries.containsKey(FIELD_PERMS)) {
            return null;
        }
        List<String> roles = parse((String) entries.get(FIELD_ROLES), adminId);
        List<String> perms = parse((String) entries.get(FIELD_PERMS), adminId);
        if (roles == null || perms == null) {
            return null;
        }
        return new AdminAuthSnapshot(roles, perms);
    }

    /**
     * 写入缓存快照并刷新 TTL。
     */
    public void put(Long adminId, AdminAuthSnapshot snapshot) {
        String key = key(adminId);
        Map<String, String> values = new HashMap<>(2);
        values.put(FIELD_ROLES, serialize(snapshot == null ? null : snapshot.getRoles()));
        values.put(FIELD_PERMS, serialize(snapshot == null ? null : snapshot.getPerms()));
        redisTemplate.opsForHash().putAll(key, values);
        redisTemplate.expire(key, TTL);
    }

    /**
     * 清理指定管理员的缓存。
     */
    public void evict(Long adminId) {
        redisTemplate.delete(key(adminId));
    }

    /**
     * 缓存 key 规则。
     */
    public static String key(Long adminId) {
        return KEY_PREFIX + adminId;
    }

    private static String serialize(List<String> values) {
        try {
            return OBJECT_MAPPER.writeValueAsString(values == null ? Collections.emptyList() : values);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("serialize admin auth cache failed", ex);
        }
    }

    private static List<String> parse(String value, Long adminId) {
        if (value == null || value.isEmpty()) {
            return new ArrayList<>(0);
        }
        try {
            List<String> parsed = OBJECT_MAPPER.readValue(value, STRING_LIST_TYPE);
            return parsed == null ? new ArrayList<>(0) : parsed;
        } catch (JsonProcessingException ex) {
            log.warn("parse admin auth cache failed, adminId={}", adminId, ex);
            return null;
        }
    }
}
