package com.chenyie7.fox.service.admin.security;

import com.chenyie7.fox.framework.util.JsonUtils;
import com.chenyie7.fox.framework.util.RedisUtils;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;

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

    private static final TypeReference<List<String>> STRING_LIST_TYPE =
            new TypeReference<List<String>>() {
            };

    private final RedisUtils redisUtils;

    /**
     * 读取缓存快照；不存在、字段不完整或内容非法时返回 null。
     */
    public AdminAuthSnapshot get(Long adminId) {
        Map<String, Object> entries = redisUtils.getHash(key(adminId));
        if (entries == null || !entries.containsKey(FIELD_ROLES) || !entries.containsKey(FIELD_PERMS)) {
            return null;
        }
        List<String> roles = parse(entries.get(FIELD_ROLES), adminId);
        List<String> perms = parse(entries.get(FIELD_PERMS), adminId);
        if (roles == null || perms == null) {
            return null;
        }
        return new AdminAuthSnapshot(roles, perms);
    }

    /**
     * 写入缓存快照并刷新 TTL。
     */
    public void put(Long adminId, AdminAuthSnapshot snapshot) {
        Map<String, Object> values = new HashMap<>(2);
        values.put(FIELD_ROLES, snapshot == null || snapshot.getRoles() == null
                ? Collections.emptyList() : snapshot.getRoles());
        values.put(FIELD_PERMS, snapshot == null || snapshot.getPerms() == null
                ? Collections.emptyList() : snapshot.getPerms());
        redisUtils.putHash(key(adminId), values, TTL);
    }

    /**
     * 清理指定管理员的缓存。
     */
    public void evict(Long adminId) {
        redisUtils.delete(key(adminId));
    }

    /**
     * 缓存 key 规则。
     */
    public static String key(Long adminId) {
        return KEY_PREFIX + adminId;
    }

    private static List<String> parse(Object value, Long adminId) {
        if (value == null) {
            return new ArrayList<>(0);
        }
        if (value instanceof String && ((String) value).isEmpty()) {
            return new ArrayList<>(0);
        }
        try {
            List<String> parsed = value instanceof String
                    ? JsonUtils.fromJson((String) value, STRING_LIST_TYPE)
                    : JsonUtils.convert(value, STRING_LIST_TYPE);
            return parsed == null ? new ArrayList<>(0) : parsed;
        } catch (RuntimeException ex) {
            log.warn("parse admin auth cache failed, adminId={}", adminId, ex);
            return null;
        }
    }
}
