package com.chenyie7.fox.service.admin.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * AdminAuthCacheTest。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
class AdminAuthCacheTest {

    private StringRedisTemplate redisTemplate;
    private HashOperations<String, Object, Object> hashOperations;
    private AdminAuthCache cache;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        redisTemplate = mock(StringRedisTemplate.class);
        hashOperations = mock(HashOperations.class);
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        cache = new AdminAuthCache(redisTemplate);
    }

    @Test
    void shouldUseExpectedRedisKeyAndTtl() {
        assertEquals("fox:admin:auth:12", AdminAuthCache.key(12L));
        assertEquals(30L, AdminAuthCache.TTL.toMinutes());
    }

    @Test
    void shouldReturnNullWhenKeyMissing() {
        when(hashOperations.entries("fox:admin:auth:5")).thenReturn(new HashMap<>());

        assertNull(cache.get(5L));
    }

    @Test
    void shouldReturnNullWhenEntriesIncomplete() {
        Map<Object, Object> entries = new HashMap<>();
        entries.put("roles", "super_admin");
        when(hashOperations.entries("fox:admin:auth:5")).thenReturn(entries);

        assertNull(cache.get(5L));
    }

    @Test
    void shouldReturnSnapshotWhenEntriesPresent() {
        Map<Object, Object> entries = new HashMap<>();
        entries.put("roles", "[\"super_admin\",\"operator\"]");
        entries.put("perms", "[\"account:list\",\"role:list\"]");
        when(hashOperations.entries("fox:admin:auth:5")).thenReturn(entries);

        AdminAuthSnapshot snapshot = cache.get(5L);

        assertEquals(List.of("super_admin", "operator"), snapshot.getRoles());
        assertEquals(List.of("account:list", "role:list"), snapshot.getPerms());
    }

    @Test
    void shouldReturnEmptyListsWhenCachedValuesAreEmptyStrings() {
        Map<Object, Object> entries = new HashMap<>();
        entries.put("roles", "[]");
        entries.put("perms", "[]");
        when(hashOperations.entries("fox:admin:auth:5")).thenReturn(entries);

        AdminAuthSnapshot snapshot = cache.get(5L);

        assertTrue(snapshot.getRoles().isEmpty());
        assertTrue(snapshot.getPerms().isEmpty());
    }

    @Test
    void shouldWriteRolesPermsAndExpireWhenPuttingSnapshot() {
        AdminAuthSnapshot snapshot = new AdminAuthSnapshot(List.of("operator"), List.of("account:list", "role:list"));

        cache.put(7L, snapshot);

        verify(hashOperations).putAll(eq("fox:admin:auth:7"), eq(Map.of(
                "roles", "[\"operator\"]",
                "perms", "[\"account:list\",\"role:list\"]")));
        verify(redisTemplate).expire("fox:admin:auth:7", AdminAuthCache.TTL);
    }

    @Test
    void shouldWriteEmptyStringsWhenPuttingEmptySnapshot() {
        AdminAuthSnapshot snapshot = new AdminAuthSnapshot(Collections.emptyList(), Collections.emptyList());

        cache.put(7L, snapshot);

        verify(hashOperations).putAll(eq("fox:admin:auth:7"), eq(Map.of(
                "roles", "[]",
                "perms", "[]")));
    }

    @Test
    void shouldDeleteKeyWhenEvicting() {
        cache.evict(7L);

        verify(redisTemplate).delete("fox:admin:auth:7");
    }

    @Test
    void shouldKeepRoleCodeWithCommaAsSingleElementWhenReadingCache() {
        Map<Object, Object> entries = new HashMap<>();
        entries.put("roles", "[\"super_admin,\"]");
        entries.put("perms", "[]");
        when(hashOperations.entries("fox:admin:auth:5")).thenReturn(entries);

        AdminAuthSnapshot snapshot = cache.get(5L);

        assertEquals(List.of("super_admin,"), snapshot.getRoles());
        assertTrue(snapshot.getPerms().isEmpty());
    }
}
