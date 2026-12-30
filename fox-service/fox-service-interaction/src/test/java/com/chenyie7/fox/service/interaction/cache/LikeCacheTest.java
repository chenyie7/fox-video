package com.chenyie7.fox.service.interaction.cache;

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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.framework.util.RedisUtils;
import com.chenyie7.fox.service.interaction.constant.LikeTargetTypeEnum;
import java.time.Duration;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

/**
 * {@link LikeCache} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
class LikeCacheTest {

    private static final LikeTargetTypeEnum TYPE = LikeTargetTypeEnum.VIDEO;
    private static final Long USER_ID = 7L;
    private static final Long TARGET_ID = 123L;
    private static final String COUNT_KEY = "fox:like:count:VIDEO:123";
    private static final String USER_KEY = "fox:like:user:7:VIDEO";

    private RedisUtils redisUtils;

    private LikeCache cache;

    @BeforeEach
    void setUp() {
        redisUtils = mock(RedisUtils.class);
        cache = new LikeCache(redisUtils);
    }

    @Test
    void shouldBuildExpectedCacheKeys() {
        assertEquals(COUNT_KEY, LikeCache.countKey(TYPE, TARGET_ID));
        assertEquals(USER_KEY, LikeCache.userKey(USER_ID, TYPE));
    }

    @Test
    void shouldReturnCachedCountWhenPresent() {
        when(redisUtils.get(COUNT_KEY, Long.class)).thenReturn(5L);

        Long count = cache.getCount(TYPE, TARGET_ID);

        assertEquals(5L, count);
        verify(redisUtils, never()).delete(anyString());
    }

    @Test
    void shouldReturnNullWithoutDeleteWhenCountKeyMissing() {
        when(redisUtils.get(COUNT_KEY, Long.class)).thenReturn(null);

        assertNull(cache.getCount(TYPE, TARGET_ID));
        verify(redisUtils, never()).delete(anyString());
    }

    @Test
    void shouldDeleteKeyAndReturnNullWhenCachedCountInvalid() {
        when(redisUtils.get(COUNT_KEY, Long.class)).thenThrow(new IllegalArgumentException("invalid"));

        assertNull(cache.getCount(TYPE, TARGET_ID));

        verify(redisUtils).delete(COUNT_KEY);
    }

    @Test
    void shouldDeleteKeyAndReturnNullWhenCachedCountNegative() {
        when(redisUtils.get(COUNT_KEY, Long.class)).thenReturn(-1L);

        assertNull(cache.getCount(TYPE, TARGET_ID));

        verify(redisUtils).delete(COUNT_KEY);
    }

    @Test
    void shouldDeleteKeyAndReturnNullWhenReadingCountFails() {
        when(redisUtils.get(COUNT_KEY, Long.class)).thenThrow(new RuntimeException("redis down"));

        assertNull(cache.getCount(TYPE, TARGET_ID));

        verify(redisUtils).delete(COUNT_KEY);
    }

    @Test
    void shouldNotPropagateWhenDeletingKeyAlsoFails() {
        when(redisUtils.get(COUNT_KEY, Long.class)).thenThrow(new RuntimeException("redis down"));
        when(redisUtils.delete(COUNT_KEY)).thenThrow(new RuntimeException("delete failed"));

        assertDoesNotThrow(() -> assertNull(cache.getCount(TYPE, TARGET_ID)));
    }

    @Test
    void shouldPutCountWithJitteredTtlInExpectedRange() {
        cache.putCount(TYPE, TARGET_ID, 5L);

        ArgumentCaptor<Duration> ttlCaptor = ArgumentCaptor.forClass(Duration.class);
        verify(redisUtils).set(eq(COUNT_KEY), eq(5L), ttlCaptor.capture());
        assertTtlInRange(ttlCaptor.getValue(), LikeCache.COUNT_TTL, LikeCache.COUNT_TTL_JITTER_SECONDS);
    }

    @Test
    void shouldDeleteKeyAndNotThrowWhenPuttingCountFails() {
        doThrow(new RuntimeException("redis down"))
                .when(redisUtils).set(anyString(), any(), any(Duration.class));

        assertDoesNotThrow(() -> cache.putCount(TYPE, TARGET_ID, 5L));

        verify(redisUtils).delete(COUNT_KEY);
    }

    @Test
    void shouldIncrementCountIfPresentWithGivenDelta() {
        cache.incrementCountIfPresent(TYPE, TARGET_ID, -1L);

        verify(redisUtils).execute(eq(LikeCache.INCREMENT_IF_PRESENT_SCRIPT),
                eq(Collections.singletonList(COUNT_KEY)), eq("-1"));
    }

    @Test
    void shouldDeleteKeyAndNotThrowWhenIncrementingCountFails() {
        doThrow(new RuntimeException("redis down"))
                .when(redisUtils).execute(eq(LikeCache.INCREMENT_IF_PRESENT_SCRIPT),
                        eq(Collections.singletonList(COUNT_KEY)), eq("1"));

        assertDoesNotThrow(() -> cache.incrementCountIfPresent(TYPE, TARGET_ID, 1L));

        verify(redisUtils).delete(COUNT_KEY);
    }

    @Test
    void shouldReturnTrueWhenTargetInLikedSet() {
        when(redisUtils.isMember(USER_KEY, TARGET_ID)).thenReturn(Boolean.TRUE);

        assertEquals(Boolean.TRUE, cache.findLiked(USER_ID, TYPE, TARGET_ID));
        verify(redisUtils, never()).hasKey(anyString());
    }

    @Test
    void shouldReturnFalseWhenLikedSetExistsButTargetMissing() {
        when(redisUtils.isMember(USER_KEY, TARGET_ID)).thenReturn(Boolean.FALSE);
        when(redisUtils.hasKey(USER_KEY)).thenReturn(Boolean.TRUE);

        assertEquals(Boolean.FALSE, cache.findLiked(USER_ID, TYPE, TARGET_ID));
    }

    @Test
    void shouldReturnNullWhenLikedSetKeyMissing() {
        when(redisUtils.isMember(USER_KEY, TARGET_ID)).thenReturn(Boolean.FALSE);
        when(redisUtils.hasKey(USER_KEY)).thenReturn(Boolean.FALSE);

        assertNull(cache.findLiked(USER_ID, TYPE, TARGET_ID));
    }

    @Test
    void shouldDeleteKeyAndReturnNullWhenReadingLikedFails() {
        when(redisUtils.isMember(USER_KEY, TARGET_ID)).thenThrow(new RuntimeException("redis down"));

        assertNull(cache.findLiked(USER_ID, TYPE, TARGET_ID));

        verify(redisUtils).delete(USER_KEY);
    }

    @Test
    void shouldReturnEmptyMapWhenBatchQueryTargetsEmpty() {
        assertTrue(cache.findLikedBatch(USER_ID, TYPE, Collections.emptyList()).get().isEmpty());
        assertTrue(cache.findLikedBatch(USER_ID, TYPE, null).get().isEmpty());
        verifyNoInteractions(redisUtils);
    }

    @Test
    void shouldReturnEmptyWhenBatchLikedSetMissing() {
        Map<Object, Boolean> flags = new HashMap<>();
        flags.put(1L, Boolean.FALSE);
        flags.put(2L, Boolean.FALSE);
        when(redisUtils.isMemberBatch(USER_KEY, List.of(1L, 2L))).thenReturn(flags);
        when(redisUtils.hasKey(USER_KEY)).thenReturn(Boolean.FALSE);

        assertTrue(cache.findLikedBatch(USER_ID, TYPE, List.of(1L, 2L)).isEmpty());
    }

    @Test
    void shouldCheckMembershipBeforeKeyExistenceWhenBatchReading() {
        Map<Object, Boolean> flags = new HashMap<>();
        flags.put(1L, Boolean.FALSE);
        when(redisUtils.isMemberBatch(USER_KEY, List.of(1L))).thenReturn(flags);
        when(redisUtils.hasKey(USER_KEY)).thenReturn(Boolean.FALSE);

        assertTrue(cache.findLikedBatch(USER_ID, TYPE, List.of(1L)).isEmpty());

        InOrder order = inOrder(redisUtils);
        order.verify(redisUtils).isMemberBatch(USER_KEY, List.of(1L));
        order.verify(redisUtils).hasKey(USER_KEY);
    }

    @Test
    void shouldReturnLikedFlagsWhenBatchLikedSetExists() {
        Map<Object, Boolean> flags = new HashMap<>();
        flags.put(1L, Boolean.TRUE);
        flags.put(2L, Boolean.FALSE);
        when(redisUtils.isMemberBatch(USER_KEY, List.of(1L, 2L, 3L))).thenReturn(flags);
        when(redisUtils.hasKey(USER_KEY)).thenReturn(Boolean.TRUE);

        Map<Long, Boolean> result = cache.findLikedBatch(USER_ID, TYPE, List.of(1L, 2L, 3L)).get();

        assertEquals(Boolean.TRUE, result.get(1L));
        assertEquals(Boolean.FALSE, result.get(2L));
        assertEquals(Boolean.FALSE, result.get(3L));
    }

    @Test
    void shouldTreatNullBatchFlagsAsNotLiked() {
        when(redisUtils.isMemberBatch(USER_KEY, List.of(1L))).thenReturn(null);
        when(redisUtils.hasKey(USER_KEY)).thenReturn(Boolean.TRUE);

        Map<Long, Boolean> result = cache.findLikedBatch(USER_ID, TYPE, List.of(1L)).get();

        assertFalse(result.get(1L));
    }

    @Test
    void shouldDeleteKeyAndReturnNullWhenBatchLikedReadFails() {
        when(redisUtils.isMemberBatch(USER_KEY, List.of(1L)))
                .thenThrow(new RuntimeException("redis down"));

        assertTrue(cache.findLikedBatch(USER_ID, TYPE, List.of(1L)).isEmpty());

        verify(redisUtils).delete(USER_KEY);
        verify(redisUtils, never()).hasKey(anyString());
    }

    @Test
    void shouldPutLikedMembersAtomicallyWithJitteredTtlInExpectedRange() {
        cache.putLiked(USER_ID, TYPE, Arrays.asList(1L, 2L));

        ArgumentCaptor<Object[]> argsCaptor = ArgumentCaptor.forClass(Object[].class);
        verify(redisUtils).execute(eq(LikeCache.PUT_LIKED_SCRIPT),
                eq(Collections.singletonList(USER_KEY)), argsCaptor.capture());
        Object[] args = argsCaptor.getValue();
        assertEquals(3, args.length);
        assertTtlMillisInRange(Long.parseLong((String) args[0]));
        assertEquals("1", args[1]);
        assertEquals("2", args[2]);
    }

    @Test
    void shouldPutSentinelAtomicallyWhenPuttingEmptyLikedSet() {
        cache.putLiked(USER_ID, TYPE, Collections.emptyList());

        ArgumentCaptor<Object[]> argsCaptor = ArgumentCaptor.forClass(Object[].class);
        verify(redisUtils).execute(eq(LikeCache.PUT_LIKED_SCRIPT),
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
        verify(redisUtils).execute(eq(LikeCache.PUT_LIKED_SCRIPT),
                eq(Collections.singletonList(USER_KEY)), argsCaptor.capture());
        Object[] args = argsCaptor.getValue();
        assertEquals(2, args.length);
        assertTtlMillisInRange(Long.parseLong((String) args[0]));
        assertEquals(LikeCache.EMPTY_SENTINEL, args[1]);
    }

    @Test
    void shouldDeleteKeyAndNotThrowWhenPuttingLikedFails() {
        doThrow(new RuntimeException("redis down"))
                .when(redisUtils).execute(eq(LikeCache.PUT_LIKED_SCRIPT),
                        eq(Collections.singletonList(USER_KEY)), any(Object[].class));

        assertDoesNotThrow(() -> cache.putLiked(USER_ID, TYPE, List.of(1L)));

        verify(redisUtils).delete(USER_KEY);
    }

    @Test
    void shouldAddLikedOnlyWhenSetKeyPresentViaScript() {
        cache.addLiked(USER_ID, TYPE, TARGET_ID);

        verify(redisUtils).execute(eq(LikeCache.ADD_LIKED_IF_PRESENT_SCRIPT),
                eq(Collections.singletonList(USER_KEY)), eq("123"));
    }

    @Test
    void shouldDeleteKeyAndNotThrowWhenAddingLikedFails() {
        doThrow(new RuntimeException("redis down"))
                .when(redisUtils).execute(eq(LikeCache.ADD_LIKED_IF_PRESENT_SCRIPT),
                        eq(Collections.singletonList(USER_KEY)), eq("123"));

        assertDoesNotThrow(() -> cache.addLiked(USER_ID, TYPE, TARGET_ID));

        verify(redisUtils).delete(USER_KEY);
    }

    @Test
    void shouldRemoveLikedMember() {
        cache.removeLiked(USER_ID, TYPE, TARGET_ID);

        verify(redisUtils).removeFromSet(USER_KEY, TARGET_ID);
    }

    @Test
    void shouldDeleteKeyAndNotThrowWhenRemovingLikedFails() {
        doThrow(new RuntimeException("redis down")).when(redisUtils).removeFromSet(USER_KEY, TARGET_ID);

        assertDoesNotThrow(() -> cache.removeLiked(USER_ID, TYPE, TARGET_ID));

        verify(redisUtils).delete(USER_KEY);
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
