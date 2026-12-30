package com.chenyie7.fox.service.admin.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.framework.config.JacksonConfig;
import com.chenyie7.fox.framework.util.JsonUtils;
import com.chenyie7.fox.framework.util.RedisUtils;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * AdminAuthCacheTest。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
class AdminAuthCacheTest {

    private RedisUtils redisUtils;
    private AdminAuthCache cache;

    @BeforeEach
    void setUp() {
        JsonMapper.Builder builder = JsonMapper.builder();
        JacksonConfig.configureLongToString(builder);
        JsonUtils.init(builder.build());
        redisUtils = mock(RedisUtils.class);
        cache = new AdminAuthCache(redisUtils);
    }

    @AfterEach
    void tearDown() {
        JsonUtils.reset();
    }

    @Test
    void shouldUseExpectedRedisKeyAndTtl() {
        assertEquals("fox:admin:auth:12", AdminAuthCache.key(12L));
        assertEquals(30L, AdminAuthCache.TTL.toMinutes());
    }

    @Test
    void shouldReturnNullWhenKeyMissing() {
        when(redisUtils.getHash("fox:admin:auth:5")).thenReturn(new HashMap<>());

        assertNull(cache.get(5L));
    }

    @Test
    void shouldReturnNullWhenEntriesIncomplete() {
        Map<String, Object> entries = new HashMap<>();
        entries.put("roles", List.of("super_admin"));
        when(redisUtils.getHash("fox:admin:auth:5")).thenReturn(entries);

        assertNull(cache.get(5L));
    }

    @Test
    void shouldReturnSnapshotWhenEntriesPresent() {
        Map<String, Object> entries = new HashMap<>();
        entries.put("roles", List.of("super_admin", "operator"));
        entries.put("perms", List.of("account:list", "role:list"));
        when(redisUtils.getHash("fox:admin:auth:5")).thenReturn(entries);

        AdminAuthSnapshot snapshot = cache.get(5L);

        assertEquals(List.of("super_admin", "operator"), snapshot.getRoles());
        assertEquals(List.of("account:list", "role:list"), snapshot.getPerms());
    }

    @Test
    void shouldReadLegacyJsonStringValuesWhenEntriesPresent() {
        Map<String, Object> entries = new HashMap<>();
        entries.put("roles", "[\"super_admin\"]");
        entries.put("perms", "[]");
        when(redisUtils.getHash("fox:admin:auth:5")).thenReturn(entries);

        AdminAuthSnapshot snapshot = cache.get(5L);

        assertEquals(List.of("super_admin"), snapshot.getRoles());
        assertTrue(snapshot.getPerms().isEmpty());
    }

    @Test
    void shouldReturnEmptyListsWhenCachedValuesAreEmptyStrings() {
        Map<String, Object> entries = new HashMap<>();
        entries.put("roles", "[]");
        entries.put("perms", "[]");
        when(redisUtils.getHash("fox:admin:auth:5")).thenReturn(entries);

        AdminAuthSnapshot snapshot = cache.get(5L);

        assertTrue(snapshot.getRoles().isEmpty());
        assertTrue(snapshot.getPerms().isEmpty());
    }

    @Test
    void shouldReturnNullWhenCachedValueIsInvalidJson() {
        Map<String, Object> entries = new HashMap<>();
        entries.put("roles", "{invalid");
        entries.put("perms", "[]");
        when(redisUtils.getHash("fox:admin:auth:5")).thenReturn(entries);

        assertNull(cache.get(5L));
    }

    @Test
    void shouldWriteRolesPermsAndExpireWhenPuttingSnapshot() {
        AdminAuthSnapshot snapshot = new AdminAuthSnapshot(List.of("operator"), List.of("account:list", "role:list"));

        cache.put(7L, snapshot);

        verify(redisUtils).putHash(eq("fox:admin:auth:7"), eq(Map.of(
                "roles", List.of("operator"),
                "perms", List.of("account:list", "role:list"))), eq(AdminAuthCache.TTL));
    }

    @Test
    void shouldWriteEmptyListsWhenPuttingEmptySnapshot() {
        AdminAuthSnapshot snapshot = new AdminAuthSnapshot(Collections.emptyList(), Collections.emptyList());

        cache.put(7L, snapshot);

        verify(redisUtils).putHash(eq("fox:admin:auth:7"), eq(Map.of(
                "roles", List.of(),
                "perms", List.of())), eq(AdminAuthCache.TTL));
    }

    @Test
    void shouldWriteEmptyListsWhenPuttingNullSnapshot() {
        cache.put(7L, null);

        verify(redisUtils).putHash(eq("fox:admin:auth:7"), eq(Map.of(
                "roles", List.of(),
                "perms", List.of())), eq(AdminAuthCache.TTL));
    }

    @Test
    void shouldDeleteKeyWhenEvicting() {
        cache.evict(7L);

        verify(redisUtils).delete("fox:admin:auth:7");
    }

    @Test
    void shouldKeepRoleCodeWithCommaAsSingleElementWhenReadingCache() {
        Map<String, Object> entries = new HashMap<>();
        entries.put("roles", List.of("super_admin,"));
        entries.put("perms", List.of());
        when(redisUtils.getHash("fox:admin:auth:5")).thenReturn(entries);

        AdminAuthSnapshot snapshot = cache.get(5L);

        assertEquals(List.of("super_admin,"), snapshot.getRoles());
        assertTrue(snapshot.getPerms().isEmpty());
    }
}
