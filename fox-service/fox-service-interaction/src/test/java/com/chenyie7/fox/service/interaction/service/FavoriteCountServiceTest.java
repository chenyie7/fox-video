package com.chenyie7.fox.service.interaction.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.framework.concurrent.FoxTaskScheduler;
import com.chenyie7.fox.framework.util.RedisUtils;
import com.chenyie7.fox.service.interaction.enums.FavoriteTargetTypeEnum;
import com.chenyie7.fox.service.interaction.mapper.FavoriteItemMapper;
import com.chenyie7.fox.service.interaction.model.IdCount;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * FavoriteCountServiceTest。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
class FavoriteCountServiceTest {

    private static final String KEY_10 = "fox:favorite:count:VIDEO:10";

    private RedisUtils redisUtils;

    private FavoriteItemMapper itemMapper;

    private FoxTaskScheduler taskScheduler;

    private FavoriteCountService countService;

    @BeforeEach
    void setUp() {
        redisUtils = mock(RedisUtils.class);
        itemMapper = mock(FavoriteItemMapper.class);
        taskScheduler = mock(FoxTaskScheduler.class);
        countService = new FavoriteCountService(redisUtils, itemMapper, taskScheduler, 0L);
    }

    @Test
    void shouldBuildCacheKeyFromTargetTypeAndId() {
        assertEquals("fox:favorite:count:VIDEO:123", FavoriteCountService.key(FavoriteTargetTypeEnum.VIDEO, 123L));
    }

    @Test
    void shouldReturnCachedCountWithoutQueryingDbWhenCacheHit() {
        when(redisUtils.get(KEY_10, Long.class)).thenReturn(5L);

        long count = countService.getCount(FavoriteTargetTypeEnum.VIDEO, 10L);

        assertEquals(5L, count);
        verifyNoInteractions(itemMapper);
        verify(redisUtils, never()).set(anyString(), any(), any(Duration.class));
    }

    @Test
    void shouldQueryDbAndBackfillCacheWithJitterWhenCacheMiss() {
        when(redisUtils.get(KEY_10, Long.class)).thenReturn(null);
        when(itemMapper.countDistinctUsersByTarget(1, 10L)).thenReturn(3L);

        long count = countService.getCount(FavoriteTargetTypeEnum.VIDEO, 10L);

        assertEquals(3L, count);
        ArgumentCaptor<Duration> ttlCaptor = ArgumentCaptor.forClass(Duration.class);
        verify(redisUtils).set(eq(KEY_10), eq(3L), ttlCaptor.capture());
        assertTrue(ttlCaptor.getValue().compareTo(FavoriteCountService.BASE_TTL) >= 0);
        assertTrue(ttlCaptor.getValue().compareTo(
                FavoriteCountService.BASE_TTL.plusSeconds(FavoriteCountService.JITTER_MAX_SECONDS)) <= 0);
    }

    @Test
    void shouldCacheZeroCountWhenNoFavorites() {
        when(redisUtils.get(KEY_10, Long.class)).thenReturn(null);
        when(itemMapper.countDistinctUsersByTarget(1, 10L)).thenReturn(0L);

        long count = countService.getCount(FavoriteTargetTypeEnum.VIDEO, 10L);

        assertEquals(0L, count);
        verify(redisUtils).set(eq(KEY_10), eq(0L), any(Duration.class));
    }

    @Test
    void shouldFallbackToDbWhenRedisReadFails() {
        when(redisUtils.get(KEY_10, Long.class)).thenThrow(new IllegalStateException("redis down"));
        when(itemMapper.countDistinctUsersByTarget(1, 10L)).thenReturn(4L);

        long count = countService.getCount(FavoriteTargetTypeEnum.VIDEO, 10L);

        assertEquals(4L, count);
        verify(redisUtils).set(eq(KEY_10), eq(4L), any(Duration.class));
    }

    @Test
    void shouldReturnDbCountWhenRedisWriteFails() {
        when(redisUtils.get(KEY_10, Long.class)).thenReturn(null);
        when(itemMapper.countDistinctUsersByTarget(1, 10L)).thenReturn(7L);
        doThrow(new IllegalStateException("redis down"))
                .when(redisUtils).set(eq(KEY_10), eq(7L), any(Duration.class));

        long count = countService.getCount(FavoriteTargetTypeEnum.VIDEO, 10L);

        assertEquals(7L, count);
    }

    @Test
    void shouldTreatInvalidCachedValueAsMiss() {
        when(redisUtils.get(KEY_10, Long.class)).thenThrow(new IllegalArgumentException("invalid"));
        when(itemMapper.countDistinctUsersByTarget(1, 10L)).thenReturn(2L);

        assertEquals(2L, countService.getCount(FavoriteTargetTypeEnum.VIDEO, 10L));
        verify(redisUtils).set(eq(KEY_10), eq(2L), any(Duration.class));
    }

    @Test
    void shouldTreatNegativeCachedValueAsMiss() {
        when(redisUtils.get(KEY_10, Long.class)).thenReturn(-1L);
        when(itemMapper.countDistinctUsersByTarget(1, 10L)).thenReturn(1L);

        assertEquals(1L, countService.getCount(FavoriteTargetTypeEnum.VIDEO, 10L));
        verify(redisUtils).set(eq(KEY_10), eq(1L), any(Duration.class));
    }

    @Test
    void shouldReturnZeroWhenCacheMissAndDbZero() {
        when(redisUtils.get(KEY_10, Long.class)).thenReturn(null);
        when(itemMapper.countDistinctUsersByTarget(1, 10L)).thenReturn(0L);

        assertEquals(0L, countService.getCount(FavoriteTargetTypeEnum.VIDEO, 10L));
        verify(redisUtils).set(eq(KEY_10), eq(0L), any(Duration.class));
    }

    @Test
    void shouldReturnZeroWhenTypeOrTargetIdNull() {
        assertEquals(0L, countService.getCount(null, 10L));
        assertEquals(0L, countService.getCount(FavoriteTargetTypeEnum.VIDEO, null));
        verifyNoInteractions(redisUtils, itemMapper);
    }

    @Test
    void shouldEvictCache() {
        countService.evict(FavoriteTargetTypeEnum.VIDEO, 10L);

        verify(redisUtils).delete(KEY_10);
    }

    @Test
    void shouldSwallowRedisExceptionWhenEvict() {
        when(redisUtils.delete(KEY_10)).thenThrow(new IllegalStateException("redis down"));

        assertDoesNotThrow(() -> countService.evict(FavoriteTargetTypeEnum.VIDEO, 10L));
        verify(redisUtils).delete(KEY_10);
    }

    @Test
    void shouldIgnoreEvictWhenTypeOrTargetIdNull() {
        countService.evict(null, 10L);
        countService.evict(FavoriteTargetTypeEnum.VIDEO, null);

        verifyNoInteractions(redisUtils);
    }

    @Test
    void shouldEvictImmediatelyWhenNoTransaction() {
        countService.evictAfterCommit(FavoriteTargetTypeEnum.VIDEO, 10L);

        verify(redisUtils).delete(KEY_10);
    }

    @Test
    void shouldScheduleDelayedRetryOnUnifiedTaskSchedulerWhenDelayConfigured() {
        FavoriteCountService delayedService = new FavoriteCountService(redisUtils, itemMapper, taskScheduler, 500L);
        ArgumentCaptor<Runnable> taskCaptor = ArgumentCaptor.forClass(Runnable.class);

        delayedService.evictAfterCommit(FavoriteTargetTypeEnum.VIDEO, 10L);

        verify(redisUtils).delete(KEY_10);
        verify(taskScheduler).schedule(taskCaptor.capture(), eq(500L));

        taskCaptor.getValue().run();

        verify(redisUtils, times(2)).delete(KEY_10);
    }

    @Test
    void shouldSwallowExceptionWhenSchedulingDelayedRetryFails() {
        FavoriteCountService delayedService = new FavoriteCountService(redisUtils, itemMapper, taskScheduler, 500L);
        doThrow(new IllegalStateException("pool down")).when(taskScheduler).schedule(any(Runnable.class), eq(500L));

        assertDoesNotThrow(() -> delayedService.evictAfterCommit(FavoriteTargetTypeEnum.VIDEO, 10L));
        verify(redisUtils).delete(KEY_10);
    }

    @Test
    void shouldNotScheduleDelayedRetryWhenDelayNotPositive() {
        countService.evictAfterCommit(FavoriteTargetTypeEnum.VIDEO, 10L);

        verify(redisUtils).delete(KEY_10);
        verifyNoInteractions(taskScheduler);
    }

    @Test
    void shouldEvictMultipleDistinctTargetsImmediatelyWhenNoTransaction() {
        countService.evictAfterCommit(FavoriteTargetTypeEnum.VIDEO, Arrays.asList(1L, 2L, 1L, null));

        verify(redisUtils).delete("fox:favorite:count:VIDEO:1");
        verify(redisUtils).delete("fox:favorite:count:VIDEO:2");
        verify(redisUtils, times(2)).delete(anyString());
    }

    @Test
    void shouldIgnoreEmptyEvictAfterCommitInputs() {
        countService.evictAfterCommit(null, 10L);
        countService.evictAfterCommit(FavoriteTargetTypeEnum.VIDEO, (Long) null);
        countService.evictAfterCommit(null, Collections.singletonList(10L));
        countService.evictAfterCommit(FavoriteTargetTypeEnum.VIDEO, Collections.emptyList());
        countService.evictAfterCommit(FavoriteTargetTypeEnum.VIDEO, (List<Long>) null);
        countService.evictAfterCommit(FavoriteTargetTypeEnum.VIDEO, Collections.singletonList(null));

        verifyNoInteractions(redisUtils);
    }

    @Test
    void shouldEvictOnlyAfterTransactionCommitWhenSynchronizationActive() {
        TransactionSynchronizationManager.initSynchronization();
        try {
            countService.evictAfterCommit(FavoriteTargetTypeEnum.VIDEO, 10L);
            verifyNoInteractions(redisUtils);

            List<TransactionSynchronization> synchronizations =
                    new ArrayList<>(TransactionSynchronizationManager.getSynchronizations());
            assertEquals(1, synchronizations.size());
            synchronizations.get(0).afterCommit();

            verify(redisUtils).delete(KEY_10);
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void shouldReturnEmptyBatchWhenNoTargets() {
        assertTrue(countService.getCounts(FavoriteTargetTypeEnum.VIDEO, null).isEmpty());
        assertTrue(countService.getCounts(FavoriteTargetTypeEnum.VIDEO, Collections.emptyList()).isEmpty());
        assertTrue(countService.getCounts(null, Collections.singletonList(1L)).isEmpty());
        assertTrue(countService.getCounts(FavoriteTargetTypeEnum.VIDEO, Collections.singletonList(null)).isEmpty());

        verifyNoInteractions(redisUtils, itemMapper);
    }

    @Test
    void shouldReturnCachedCountsWithoutQueryingDbWhenAllHit() {
        when(redisUtils.get("fox:favorite:count:VIDEO:1", Long.class)).thenReturn(2L);
        when(redisUtils.get("fox:favorite:count:VIDEO:2", Long.class)).thenReturn(0L);

        Map<Long, Long> counts = countService.getCounts(FavoriteTargetTypeEnum.VIDEO, Arrays.asList(1L, 2L, 1L));

        assertEquals(2, counts.size());
        assertEquals(2L, counts.get(1L));
        assertEquals(0L, counts.get(2L));
        verifyNoInteractions(itemMapper);
        verify(redisUtils, never()).set(anyString(), any(), any(Duration.class));
    }

    @Test
    void shouldQueryDbForMissesAndBackfillZerosWhenPartialHit() {
        when(redisUtils.get("fox:favorite:count:VIDEO:1", Long.class)).thenReturn(2L);
        when(redisUtils.get("fox:favorite:count:VIDEO:2", Long.class)).thenReturn(null);
        when(redisUtils.get("fox:favorite:count:VIDEO:3", Long.class)).thenReturn(null);
        IdCount row = idCount(2L, 3L);
        IdCount nullCountRow = idCount(99L, null);
        IdCount nullIdRow = idCount(null, 5L);
        when(itemMapper.countDistinctUsersByTargetIds(1, Arrays.asList(2L, 3L)))
                .thenReturn(Arrays.asList(row, null, nullCountRow, nullIdRow));

        Map<Long, Long> counts = countService.getCounts(FavoriteTargetTypeEnum.VIDEO, Arrays.asList(1L, 2L, 3L));

        assertEquals(Arrays.asList(1L, 2L, 3L), new ArrayList<>(counts.keySet()));
        assertEquals(2L, counts.get(1L));
        assertEquals(3L, counts.get(2L));
        assertEquals(0L, counts.get(3L));
        verify(redisUtils).set(eq("fox:favorite:count:VIDEO:2"), eq(3L), any(Duration.class));
        verify(redisUtils).set(eq("fox:favorite:count:VIDEO:3"), eq(0L), any(Duration.class));
    }

    @Test
    void shouldHandleNullDbRowsWhenBatchMisses() {
        when(redisUtils.get("fox:favorite:count:VIDEO:1", Long.class)).thenReturn(null);
        when(itemMapper.countDistinctUsersByTargetIds(1, Collections.singletonList(1L))).thenReturn(null);

        Map<Long, Long> counts = countService.getCounts(FavoriteTargetTypeEnum.VIDEO, Collections.singletonList(1L));

        assertEquals(1, counts.size());
        assertEquals(0L, counts.get(1L));
        verify(redisUtils).set(eq("fox:favorite:count:VIDEO:1"), eq(0L), any(Duration.class));
    }

    @Test
    void shouldFallbackToDbWhenBatchRedisReadFails() {
        when(redisUtils.get(anyString(), eq(Long.class))).thenThrow(new IllegalStateException("redis down"));
        when(itemMapper.countDistinctUsersByTargetIds(1, Collections.singletonList(1L)))
                .thenReturn(Collections.singletonList(idCount(1L, 6L)));

        Map<Long, Long> counts = countService.getCounts(FavoriteTargetTypeEnum.VIDEO, Collections.singletonList(1L));

        assertEquals(6L, counts.get(1L));
    }

    private static IdCount idCount(Long id, Long count) {
        IdCount row = new IdCount();
        row.setId(id);
        row.setCount(count);
        return row;
    }
}
