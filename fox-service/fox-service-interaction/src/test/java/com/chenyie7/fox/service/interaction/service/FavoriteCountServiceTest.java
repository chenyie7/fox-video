package com.chenyie7.fox.service.interaction.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.service.interaction.enums.FavoriteTargetType;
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
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * FavoriteCountServiceTest。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@ExtendWith(MockitoExtension.class)
class FavoriteCountServiceTest {

    private static final String KEY_10 = "fox:favorite:count:VIDEO:10";

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private FavoriteItemMapper itemMapper;

    private FavoriteCountService countService;

    @BeforeEach
    void setUp() {
        countService = new FavoriteCountService(redisTemplate, itemMapper, 0L);
    }

    @Test
    void shouldBuildCacheKeyFromTargetTypeAndId() {
        assertEquals("fox:favorite:count:VIDEO:123", FavoriteCountService.key(FavoriteTargetType.VIDEO, 123L));
    }

    @Test
    void shouldReturnCachedCountWithoutQueryingDbWhenCacheHit() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(KEY_10)).thenReturn("5");

        long count = countService.getCount(FavoriteTargetType.VIDEO, 10L);

        assertEquals(5L, count);
        verifyNoInteractions(itemMapper);
        verify(valueOperations, never()).set(anyString(), anyString(), any(Duration.class));
    }

    @Test
    void shouldQueryDbAndBackfillCacheWithJitterWhenCacheMiss() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(KEY_10)).thenReturn(null);
        when(itemMapper.countDistinctUsersByTarget(1, 10L)).thenReturn(3L);

        long count = countService.getCount(FavoriteTargetType.VIDEO, 10L);

        assertEquals(3L, count);
        ArgumentCaptor<Duration> ttlCaptor = ArgumentCaptor.forClass(Duration.class);
        verify(valueOperations).set(eq(KEY_10), eq("3"), ttlCaptor.capture());
        assertTrue(ttlCaptor.getValue().compareTo(FavoriteCountService.BASE_TTL) >= 0);
        assertTrue(ttlCaptor.getValue().compareTo(
                FavoriteCountService.BASE_TTL.plusSeconds(FavoriteCountService.JITTER_MAX_SECONDS)) <= 0);
    }

    @Test
    void shouldCacheZeroCountWhenNoFavorites() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(KEY_10)).thenReturn(null);
        when(itemMapper.countDistinctUsersByTarget(1, 10L)).thenReturn(0L);

        long count = countService.getCount(FavoriteTargetType.VIDEO, 10L);

        assertEquals(0L, count);
        verify(valueOperations).set(eq(KEY_10), eq("0"), any(Duration.class));
    }

    @Test
    void shouldFallbackToDbWhenRedisReadFails() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(KEY_10)).thenThrow(new IllegalStateException("redis down"));
        when(itemMapper.countDistinctUsersByTarget(1, 10L)).thenReturn(4L);

        long count = countService.getCount(FavoriteTargetType.VIDEO, 10L);

        assertEquals(4L, count);
        verify(valueOperations).set(eq(KEY_10), eq("4"), any(Duration.class));
    }

    @Test
    void shouldReturnDbCountWhenRedisWriteFails() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(KEY_10)).thenReturn(null);
        when(itemMapper.countDistinctUsersByTarget(1, 10L)).thenReturn(7L);
        doThrow(new IllegalStateException("redis down"))
                .when(valueOperations).set(eq(KEY_10), eq("7"), any(Duration.class));

        long count = countService.getCount(FavoriteTargetType.VIDEO, 10L);

        assertEquals(7L, count);
    }

    @Test
    void shouldTreatInvalidCachedValueAsMiss() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(KEY_10)).thenReturn("not-a-number");
        when(itemMapper.countDistinctUsersByTarget(1, 10L)).thenReturn(2L);

        assertEquals(2L, countService.getCount(FavoriteTargetType.VIDEO, 10L));
        verify(valueOperations).set(eq(KEY_10), eq("2"), any(Duration.class));
    }

    @Test
    void shouldTreatNegativeCachedValueAsMiss() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(KEY_10)).thenReturn("-1");
        when(itemMapper.countDistinctUsersByTarget(1, 10L)).thenReturn(1L);

        assertEquals(1L, countService.getCount(FavoriteTargetType.VIDEO, 10L));
        verify(valueOperations).set(eq(KEY_10), eq("1"), any(Duration.class));
    }

    @Test
    void shouldReturnZeroWhenRedisOperationsUnavailable() {
        when(redisTemplate.opsForValue()).thenReturn(null);
        when(itemMapper.countDistinctUsersByTarget(1, 10L)).thenReturn(0L);

        assertEquals(0L, countService.getCount(FavoriteTargetType.VIDEO, 10L));
        verify(redisTemplate, times(2)).opsForValue();
    }

    @Test
    void shouldReturnZeroWhenTypeOrTargetIdNull() {
        assertEquals(0L, countService.getCount(null, 10L));
        assertEquals(0L, countService.getCount(FavoriteTargetType.VIDEO, null));
        verifyNoInteractions(redisTemplate, itemMapper);
    }

    @Test
    void shouldEvictCache() {
        countService.evict(FavoriteTargetType.VIDEO, 10L);

        verify(redisTemplate).delete(KEY_10);
    }

    @Test
    void shouldSwallowRedisExceptionWhenEvict() {
        when(redisTemplate.delete(KEY_10)).thenThrow(new IllegalStateException("redis down"));

        assertDoesNotThrow(() -> countService.evict(FavoriteTargetType.VIDEO, 10L));
        verify(redisTemplate).delete(KEY_10);
    }

    @Test
    void shouldIgnoreEvictWhenTypeOrTargetIdNull() {
        countService.evict(null, 10L);
        countService.evict(FavoriteTargetType.VIDEO, null);

        verifyNoInteractions(redisTemplate);
    }

    @Test
    void shouldEvictImmediatelyWhenNoTransaction() {
        countService.evictAfterCommit(FavoriteTargetType.VIDEO, 10L);

        verify(redisTemplate).delete(KEY_10);
    }

    @Test
    void shouldEvictAgainAfterDelayedRetryWhenDelayConfigured() {
        FavoriteCountService delayedService = new FavoriteCountService(redisTemplate, itemMapper, 20L);

        delayedService.evictAfterCommit(FavoriteTargetType.VIDEO, 10L);

        verify(redisTemplate, timeout(1000).times(2)).delete(KEY_10);
    }

    @Test
    void shouldEvictMultipleDistinctTargetsImmediatelyWhenNoTransaction() {
        countService.evictAfterCommit(FavoriteTargetType.VIDEO, Arrays.asList(1L, 2L, 1L, null));

        verify(redisTemplate).delete("fox:favorite:count:VIDEO:1");
        verify(redisTemplate).delete("fox:favorite:count:VIDEO:2");
        verify(redisTemplate, times(2)).delete(anyString());
    }

    @Test
    void shouldIgnoreEmptyEvictAfterCommitInputs() {
        countService.evictAfterCommit(null, 10L);
        countService.evictAfterCommit(FavoriteTargetType.VIDEO, (Long) null);
        countService.evictAfterCommit(null, Collections.singletonList(10L));
        countService.evictAfterCommit(FavoriteTargetType.VIDEO, Collections.emptyList());
        countService.evictAfterCommit(FavoriteTargetType.VIDEO, (List<Long>) null);
        countService.evictAfterCommit(FavoriteTargetType.VIDEO, Collections.singletonList(null));

        verifyNoInteractions(redisTemplate);
    }

    @Test
    void shouldEvictOnlyAfterTransactionCommitWhenSynchronizationActive() {
        TransactionSynchronizationManager.initSynchronization();
        try {
            countService.evictAfterCommit(FavoriteTargetType.VIDEO, 10L);
            verifyNoInteractions(redisTemplate);

            List<TransactionSynchronization> synchronizations =
                    new ArrayList<>(TransactionSynchronizationManager.getSynchronizations());
            assertEquals(1, synchronizations.size());
            synchronizations.get(0).afterCommit();

            verify(redisTemplate).delete(KEY_10);
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void shouldReturnEmptyBatchWhenNoTargets() {
        assertTrue(countService.getCounts(FavoriteTargetType.VIDEO, null).isEmpty());
        assertTrue(countService.getCounts(FavoriteTargetType.VIDEO, Collections.emptyList()).isEmpty());
        assertTrue(countService.getCounts(null, Collections.singletonList(1L)).isEmpty());
        assertTrue(countService.getCounts(FavoriteTargetType.VIDEO, Collections.singletonList(null)).isEmpty());

        verifyNoInteractions(redisTemplate, itemMapper);
    }

    @Test
    void shouldReturnCachedCountsWithoutQueryingDbWhenAllHit() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("fox:favorite:count:VIDEO:1")).thenReturn("2");
        when(valueOperations.get("fox:favorite:count:VIDEO:2")).thenReturn("0");

        Map<Long, Long> counts = countService.getCounts(FavoriteTargetType.VIDEO, Arrays.asList(1L, 2L, 1L));

        assertEquals(2, counts.size());
        assertEquals(2L, counts.get(1L));
        assertEquals(0L, counts.get(2L));
        verifyNoInteractions(itemMapper);
        verify(valueOperations, never()).set(anyString(), anyString(), any(Duration.class));
    }

    @Test
    void shouldQueryDbForMissesAndBackfillZerosWhenPartialHit() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("fox:favorite:count:VIDEO:1")).thenReturn("2");
        when(valueOperations.get("fox:favorite:count:VIDEO:2")).thenReturn(null);
        when(valueOperations.get("fox:favorite:count:VIDEO:3")).thenReturn(null);
        IdCount row = idCount(2L, 3L);
        IdCount nullCountRow = idCount(99L, null);
        IdCount nullIdRow = idCount(null, 5L);
        when(itemMapper.countDistinctUsersByTargetIds(1, Arrays.asList(2L, 3L)))
                .thenReturn(Arrays.asList(row, null, nullCountRow, nullIdRow));

        Map<Long, Long> counts = countService.getCounts(FavoriteTargetType.VIDEO, Arrays.asList(1L, 2L, 3L));

        assertEquals(Arrays.asList(1L, 2L, 3L), new ArrayList<>(counts.keySet()));
        assertEquals(2L, counts.get(1L));
        assertEquals(3L, counts.get(2L));
        assertEquals(0L, counts.get(3L));
        verify(valueOperations).set(eq("fox:favorite:count:VIDEO:2"), eq("3"), any(Duration.class));
        verify(valueOperations).set(eq("fox:favorite:count:VIDEO:3"), eq("0"), any(Duration.class));
    }

    @Test
    void shouldHandleNullDbRowsWhenBatchMisses() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("fox:favorite:count:VIDEO:1")).thenReturn(null);
        when(itemMapper.countDistinctUsersByTargetIds(1, Collections.singletonList(1L))).thenReturn(null);

        Map<Long, Long> counts = countService.getCounts(FavoriteTargetType.VIDEO, Collections.singletonList(1L));

        assertEquals(0L, counts.get(1L));
        verify(valueOperations).set(eq("fox:favorite:count:VIDEO:1"), eq("0"), any(Duration.class));
    }

    @Test
    void shouldFallbackToDbWhenBatchRedisReadFails() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(anyString())).thenThrow(new IllegalStateException("redis down"));
        when(itemMapper.countDistinctUsersByTargetIds(1, Collections.singletonList(1L)))
                .thenReturn(Collections.singletonList(idCount(1L, 6L)));

        Map<Long, Long> counts = countService.getCounts(FavoriteTargetType.VIDEO, Collections.singletonList(1L));

        assertEquals(6L, counts.get(1L));
    }

    private static IdCount idCount(Long id, Long count) {
        IdCount row = new IdCount();
        row.setId(id);
        row.setCount(count);
        return row;
    }
}
