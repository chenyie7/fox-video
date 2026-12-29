package com.chenyie7.fox.service.interaction.like.cache;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.service.interaction.like.constant.LikeTargetType;
import java.time.Duration;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

/**
 * {@link LikeCache} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@ExtendWith(MockitoExtension.class)
class LikeCacheTest {

    private static final LikeTargetType TYPE = LikeTargetType.VIDEO;
    private static final Long USER_ID = 7L;
    private static final Long TARGET_ID = 123L;
    private static final String COUNT_KEY = "fox:like:count:VIDEO:123";
    private static final String USER_KEY = "fox:like:user:7:VIDEO";

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private SetOperations<String, String> setOperations;

    private LikeCache cache;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(redisTemplate.opsForSet()).thenReturn(setOperations);
        cache = new LikeCache(redisTemplate);
    }

    @Test
    void shouldBuildExpectedCacheKeys() {
        assertEquals(COUNT_KEY, LikeCache.countKey(TYPE, TARGET_ID));
        assertEquals(USER_KEY, LikeCache.userKey(USER_ID, TYPE));
    }

    @Test
    void shouldReturnCachedCountWhenPresent() {
        when(valueOperations.get(COUNT_KEY)).thenReturn("5");

        Long count = cache.getCount(TYPE, TARGET_ID);

        assertEquals(5L, count);
        verify(redisTemplate, never()).delete(anyString());
    }

    @Test
    void shouldReturnNullWithoutDeleteWhenCountKeyMissing() {
        when(valueOperations.get(COUNT_KEY)).thenReturn(null);

        assertNull(cache.getCount(TYPE, TARGET_ID));
        verify(redisTemplate, never()).delete(anyString());
    }

    @Test
    void shouldDeleteKeyAndReturnNullWhenCachedCountInvalid() {
        when(valueOperations.get(COUNT_KEY)).thenReturn("not-a-number");

        assertNull(cache.getCount(TYPE, TARGET_ID));

        verify(redisTemplate).delete(COUNT_KEY);
    }

    @Test
    void shouldDeleteKeyAndReturnNullWhenCachedCountNegative() {
        when(valueOperations.get(COUNT_KEY)).thenReturn("-1");

        assertNull(cache.getCount(TYPE, TARGET_ID));

        verify(redisTemplate).delete(COUNT_KEY);
    }

    @Test
    void shouldDeleteKeyAndReturnNullWhenReadingCountFails() {
        when(valueOperations.get(COUNT_KEY)).thenThrow(new RuntimeException("redis down"));

        assertNull(cache.getCount(TYPE, TARGET_ID));

        verify(redisTemplate).delete(COUNT_KEY);
    }

    @Test
    void shouldNotPropagateWhenDeletingKeyAlsoFails() {
        when(valueOperations.get(COUNT_KEY)).thenThrow(new RuntimeException("redis down"));
        when(redisTemplate.delete(COUNT_KEY)).thenThrow(new RuntimeException("delete failed"));

        assertDoesNotThrow(() -> assertNull(cache.getCount(TYPE, TARGET_ID)));
    }

    @Test
    void shouldPutCountWithJitteredTtlInExpectedRange() {
        cache.putCount(TYPE, TARGET_ID, 5L);

        ArgumentCaptor<Duration> ttlCaptor = ArgumentCaptor.forClass(Duration.class);
        verify(valueOperations).set(eq(COUNT_KEY), eq("5"), ttlCaptor.capture());
        assertTtlInRange(ttlCaptor.getValue(), LikeCache.COUNT_TTL, LikeCache.COUNT_TTL_JITTER_SECONDS);
    }

    @Test
    void shouldDeleteKeyAndNotThrowWhenPuttingCountFails() {
        doThrow(new RuntimeException("redis down"))
                .when(valueOperations).set(anyString(), anyString(), any(Duration.class));

        assertDoesNotThrow(() -> cache.putCount(TYPE, TARGET_ID, 5L));

        verify(redisTemplate).delete(COUNT_KEY);
    }

    @Test
    void shouldIncrementCountIfPresentWithGivenDelta() {
        cache.incrementCountIfPresent(TYPE, TARGET_ID, -1L);

        verify(redisTemplate).execute(eq(LikeCache.INCREMENT_IF_PRESENT_SCRIPT),
                eq(Collections.singletonList(COUNT_KEY)), eq("-1"));
    }

    @Test
    void shouldDeleteKeyAndNotThrowWhenIncrementingCountFails() {
        doThrow(new RuntimeException("redis down"))
                .when(redisTemplate).execute(eq(LikeCache.INCREMENT_IF_PRESENT_SCRIPT),
                        eq(Collections.singletonList(COUNT_KEY)), eq("1"));

        assertDoesNotThrow(() -> cache.incrementCountIfPresent(TYPE, TARGET_ID, 1L));

        verify(redisTemplate).delete(COUNT_KEY);
    }

    @Test
    void shouldReturnTrueWhenTargetInLikedSet() {
        when(setOperations.isMember(USER_KEY, "123")).thenReturn(Boolean.TRUE);

        assertEquals(Boolean.TRUE, cache.findLiked(USER_ID, TYPE, TARGET_ID));
        verify(redisTemplate, never()).hasKey(anyString());
    }

    @Test
    void shouldReturnFalseWhenLikedSetExistsButTargetMissing() {
        when(setOperations.isMember(USER_KEY, "123")).thenReturn(Boolean.FALSE);
        when(redisTemplate.hasKey(USER_KEY)).thenReturn(Boolean.TRUE);

        assertEquals(Boolean.FALSE, cache.findLiked(USER_ID, TYPE, TARGET_ID));
    }

    @Test
    void shouldReturnNullWhenLikedSetKeyMissing() {
        when(setOperations.isMember(USER_KEY, "123")).thenReturn(Boolean.FALSE);
        when(redisTemplate.hasKey(USER_KEY)).thenReturn(Boolean.FALSE);

        assertNull(cache.findLiked(USER_ID, TYPE, TARGET_ID));
    }

    @Test
    void shouldDeleteKeyAndReturnNullWhenReadingLikedFails() {
        when(setOperations.isMember(USER_KEY, "123")).thenThrow(new RuntimeException("redis down"));

        assertNull(cache.findLiked(USER_ID, TYPE, TARGET_ID));

        verify(redisTemplate).delete(USER_KEY);
    }

    @Test
    void shouldReturnEmptyMapWhenBatchQueryTargetsEmpty() {
        assertTrue(cache.findLikedBatch(USER_ID, TYPE, Collections.emptyList()).get().isEmpty());
        assertTrue(cache.findLikedBatch(USER_ID, TYPE, null).get().isEmpty());
        verifyNoInteractions(setOperations);
    }

    @Test
    void shouldReturnEmptyWhenBatchLikedSetMissing() {
        Map<Object, Boolean> flags = new HashMap<>();
        flags.put("1", Boolean.FALSE);
        flags.put("2", Boolean.FALSE);
        when(setOperations.isMember(eq(USER_KEY), any(Object[].class))).thenReturn(flags);
        when(redisTemplate.hasKey(USER_KEY)).thenReturn(Boolean.FALSE);

        assertTrue(cache.findLikedBatch(USER_ID, TYPE, List.of(1L, 2L)).isEmpty());
    }

    @Test
    void shouldCheckMembershipBeforeKeyExistenceWhenBatchReading() {
        Map<Object, Boolean> flags = new HashMap<>();
        flags.put("1", Boolean.FALSE);
        when(setOperations.isMember(eq(USER_KEY), any(Object[].class))).thenReturn(flags);
        when(redisTemplate.hasKey(USER_KEY)).thenReturn(Boolean.FALSE);

        assertTrue(cache.findLikedBatch(USER_ID, TYPE, List.of(1L)).isEmpty());

        InOrder order = inOrder(setOperations, redisTemplate);
        order.verify(setOperations).isMember(eq(USER_KEY), any(Object[].class));
        order.verify(redisTemplate).hasKey(USER_KEY);
    }

    @Test
    void shouldReturnLikedFlagsWhenBatchLikedSetExists() {
        Map<Object, Boolean> flags = new HashMap<>();
        flags.put("1", Boolean.TRUE);
        flags.put("2", Boolean.FALSE);
        when(setOperations.isMember(eq(USER_KEY), any(Object[].class))).thenReturn(flags);
        when(redisTemplate.hasKey(USER_KEY)).thenReturn(Boolean.TRUE);

        Map<Long, Boolean> result = cache.findLikedBatch(USER_ID, TYPE, List.of(1L, 2L, 3L)).get();

        assertEquals(Boolean.TRUE, result.get(1L));
        assertEquals(Boolean.FALSE, result.get(2L));
        assertEquals(Boolean.FALSE, result.get(3L));
    }

    @Test
    void shouldTreatNullBatchFlagsAsNotLiked() {
        when(setOperations.isMember(eq(USER_KEY), any(Object[].class))).thenReturn(null);
        when(redisTemplate.hasKey(USER_KEY)).thenReturn(Boolean.TRUE);

        Map<Long, Boolean> result = cache.findLikedBatch(USER_ID, TYPE, List.of(1L)).get();

        assertFalse(result.get(1L));
    }

    @Test
    void shouldDeleteKeyAndReturnNullWhenBatchLikedReadFails() {
        when(setOperations.isMember(eq(USER_KEY), any(Object[].class)))
                .thenThrow(new RuntimeException("redis down"));

        assertTrue(cache.findLikedBatch(USER_ID, TYPE, List.of(1L)).isEmpty());

        verify(redisTemplate).delete(USER_KEY);
        verify(redisTemplate, never()).hasKey(anyString());
    }

    @Test
    void shouldPutLikedMembersAtomicallyWithJitteredTtlInExpectedRange() {
        cache.putLiked(USER_ID, TYPE, Arrays.asList(1L, 2L));

        ArgumentCaptor<Object[]> argsCaptor = ArgumentCaptor.forClass(Object[].class);
        verify(redisTemplate).execute(eq(LikeCache.PUT_LIKED_SCRIPT),
                eq(Collections.singletonList(USER_KEY)), argsCaptor.capture());
        Object[] args = argsCaptor.getValue();
        assertEquals(3, args.length);
        assertTtlMillisInRange(Long.parseLong((String) args[0]));
        assertEquals("1", args[1]);
        assertEquals("2", args[2]);
        verifyNoInteractions(setOperations);
    }

    @Test
    void shouldPutSentinelAtomicallyWhenPuttingEmptyLikedSet() {
        cache.putLiked(USER_ID, TYPE, Collections.emptyList());

        ArgumentCaptor<Object[]> argsCaptor = ArgumentCaptor.forClass(Object[].class);
        verify(redisTemplate).execute(eq(LikeCache.PUT_LIKED_SCRIPT),
                eq(Collections.singletonList(USER_KEY)), argsCaptor.capture());
        Object[] args = argsCaptor.getValue();
        assertEquals(2, args.length);
        assertTtlMillisInRange(Long.parseLong((String) args[0]));
        assertEquals(LikeCache.EMPTY_SENTINEL, args[1]);
    }

    @Test
    void shouldPutSentinelAtomicallyWhenPuttingNullLikedSet() {
        cache.putLiked(USER_ID, TYPE, null);

        ArgumentCaptor<Object[]> argsCaptor = ArgumentCaptor.forClass(Object[].class);
        verify(redisTemplate).execute(eq(LikeCache.PUT_LIKED_SCRIPT),
                eq(Collections.singletonList(USER_KEY)), argsCaptor.capture());
        Object[] args = argsCaptor.getValue();
        assertEquals(2, args.length);
        assertTtlMillisInRange(Long.parseLong((String) args[0]));
        assertEquals(LikeCache.EMPTY_SENTINEL, args[1]);
    }

    @Test
    void shouldDeleteKeyAndNotThrowWhenPuttingLikedFails() {
        doThrow(new RuntimeException("redis down"))
                .when(redisTemplate).execute(eq(LikeCache.PUT_LIKED_SCRIPT),
                        eq(Collections.singletonList(USER_KEY)), any(Object[].class));

        assertDoesNotThrow(() -> cache.putLiked(USER_ID, TYPE, List.of(1L)));

        verify(redisTemplate).delete(USER_KEY);
    }

    @Test
    void shouldAddLikedOnlyWhenSetKeyPresentViaScript() {
        cache.addLiked(USER_ID, TYPE, TARGET_ID);

        verify(redisTemplate).execute(eq(LikeCache.ADD_LIKED_IF_PRESENT_SCRIPT),
                eq(Collections.singletonList(USER_KEY)), eq("123"));
    }

    @Test
    void shouldDeleteKeyAndNotThrowWhenAddingLikedFails() {
        doThrow(new RuntimeException("redis down"))
                .when(redisTemplate).execute(eq(LikeCache.ADD_LIKED_IF_PRESENT_SCRIPT),
                        eq(Collections.singletonList(USER_KEY)), eq("123"));

        assertDoesNotThrow(() -> cache.addLiked(USER_ID, TYPE, TARGET_ID));

        verify(redisTemplate).delete(USER_KEY);
    }

    @Test
    void shouldRemoveLikedMember() {
        cache.removeLiked(USER_ID, TYPE, TARGET_ID);

        verify(setOperations).remove(USER_KEY, "123");
    }

    @Test
    void shouldDeleteKeyAndNotThrowWhenRemovingLikedFails() {
        doThrow(new RuntimeException("redis down")).when(setOperations).remove(USER_KEY, "123");

        assertDoesNotThrow(() -> cache.removeLiked(USER_ID, TYPE, TARGET_ID));

        verify(redisTemplate).delete(USER_KEY);
    }

    private void assertTtlInRange(Duration actual, Duration base, long jitterSeconds) {
        assertTrue(actual.compareTo(base) >= 0);
        assertFalse(actual.compareTo(base.plusSeconds(jitterSeconds)) > 0);
    }

    private void assertTtlMillisInRange(long actualMillis) {
        long minMillis = LikeCache.USER_TTL.toMillis();
        long maxMillis = LikeCache.USER_TTL.plusSeconds(LikeCache.USER_TTL_JITTER_SECONDS).toMillis();
        assertTrue(actualMillis >= minMillis);
        assertTrue(actualMillis <= maxMillis);
    }
}
