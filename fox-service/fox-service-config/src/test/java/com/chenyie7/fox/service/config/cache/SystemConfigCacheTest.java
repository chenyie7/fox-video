package com.chenyie7.fox.service.config.cache;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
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
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * {@link SystemConfigCache} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
class SystemConfigCacheTest {

    private static final String CONFIG_KEY = "coin.give.max-amount";

    private static final String CACHE_KEY = "fox:sys:config:coin.give.max-amount";

    private RedisUtils redisUtils;

    private FoxTaskScheduler taskScheduler;

    private SystemConfigCache configCache;

    @BeforeEach
    void setUp() {
        redisUtils = mock(RedisUtils.class);
        taskScheduler = mock(FoxTaskScheduler.class);
        configCache = new SystemConfigCache(redisUtils, taskScheduler, 0L);
    }

    @Test
    void shouldBuildCacheKeyFromConfigKey() {
        assertEquals(CACHE_KEY, SystemConfigCache.key(CONFIG_KEY));
    }

    @Test
    void shouldReturnNullWhenConfigKeyNull() {
        assertNull(configCache.get(null));
        verifyNoInteractions(redisUtils);
    }

    @Test
    void shouldReadCacheValue() {
        when(redisUtils.get(CACHE_KEY, String.class)).thenReturn("3");

        assertEquals("3", configCache.get(CONFIG_KEY));
    }

    @Test
    void shouldReturnNullWhenCacheMiss() {
        when(redisUtils.get(CACHE_KEY, String.class)).thenReturn(null);

        assertNull(configCache.get(CONFIG_KEY));
    }

    @Test
    void shouldDegradeToNullWhenRedisReadFails() {
        when(redisUtils.get(CACHE_KEY, String.class)).thenThrow(new IllegalStateException("redis down"));

        assertNull(configCache.get(CONFIG_KEY));
    }

    @Test
    void shouldWriteCacheWithThirtyMinutesTtl() {
        configCache.put(CONFIG_KEY, "3");

        ArgumentCaptor<Duration> ttlCaptor = ArgumentCaptor.forClass(Duration.class);
        verify(redisUtils).set(eq(CACHE_KEY), eq("3"), ttlCaptor.capture());
        assertEquals(Duration.ofMinutes(30), ttlCaptor.getValue());
    }

    @Test
    void shouldIgnorePutWhenKeyOrValueNull() {
        configCache.put(null, "3");
        configCache.put(CONFIG_KEY, null);

        verifyNoInteractions(redisUtils);
    }

    @Test
    void shouldSwallowRedisExceptionWhenPut() {
        doThrow(new IllegalStateException("redis down"))
                .when(redisUtils).set(eq(CACHE_KEY), eq("3"), any(Duration.class));

        assertDoesNotThrow(() -> configCache.put(CONFIG_KEY, "3"));
        verify(redisUtils).set(eq(CACHE_KEY), eq("3"), any(Duration.class));
    }

    @Test
    void shouldEvictCache() {
        configCache.evict(CONFIG_KEY);

        verify(redisUtils).delete(CACHE_KEY);
    }

    @Test
    void shouldIgnoreEvictWhenConfigKeyNull() {
        configCache.evict(null);

        verifyNoInteractions(redisUtils);
    }

    @Test
    void shouldSwallowRedisExceptionWhenEvict() {
        when(redisUtils.delete(CACHE_KEY)).thenThrow(new IllegalStateException("redis down"));

        assertDoesNotThrow(() -> configCache.evict(CONFIG_KEY));
        verify(redisUtils).delete(CACHE_KEY);
    }

    @Test
    void shouldEvictImmediatelyWhenNoTransactionAndDelayDisabled() {
        configCache.evictAfterCommit(CONFIG_KEY);

        verify(redisUtils).delete(CACHE_KEY);
        verifyNoInteractions(taskScheduler);
    }

    @Test
    void shouldIgnoreEvictAfterCommitWhenConfigKeyNull() {
        configCache.evictAfterCommit(null);

        verifyNoInteractions(redisUtils, taskScheduler);
    }

    @Test
    void shouldScheduleDelayedRetryOnUnifiedTaskSchedulerWhenDelayConfigured() {
        SystemConfigCache delayedCache = new SystemConfigCache(redisUtils, taskScheduler, 500L);
        ArgumentCaptor<Runnable> taskCaptor = ArgumentCaptor.forClass(Runnable.class);

        delayedCache.evictAfterCommit(CONFIG_KEY);

        verify(redisUtils).delete(CACHE_KEY);
        verify(taskScheduler).schedule(taskCaptor.capture(), eq(500L));

        taskCaptor.getValue().run();

        verify(redisUtils, times(2)).delete(CACHE_KEY);
    }

    @Test
    void shouldSwallowExceptionWhenSchedulingDelayedRetryFails() {
        SystemConfigCache delayedCache = new SystemConfigCache(redisUtils, taskScheduler, 500L);
        doThrow(new IllegalStateException("pool down")).when(taskScheduler).schedule(any(Runnable.class), eq(500L));

        assertDoesNotThrow(() -> delayedCache.evictAfterCommit(CONFIG_KEY));
        verify(redisUtils).delete(CACHE_KEY);
    }

    @Test
    void shouldNotScheduleDelayedRetryWhenDelayNotPositive() {
        SystemConfigCache noRetryCache = new SystemConfigCache(redisUtils, taskScheduler, -1L);

        noRetryCache.evictAfterCommit(CONFIG_KEY);

        verify(redisUtils).delete(CACHE_KEY);
        verifyNoInteractions(taskScheduler);
    }

    @Test
    void shouldEvictOnlyAfterTransactionCommitWhenSynchronizationActive() {
        TransactionSynchronizationManager.initSynchronization();
        try {
            configCache.evictAfterCommit(CONFIG_KEY);
            verifyNoInteractions(redisUtils);

            List<TransactionSynchronization> synchronizations =
                    new ArrayList<>(TransactionSynchronizationManager.getSynchronizations());
            assertEquals(1, synchronizations.size());
            synchronizations.get(0).afterCommit();

            verify(redisUtils).delete(CACHE_KEY);
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void shouldNotEvictWhenTransactionRolledBack() {
        TransactionSynchronizationManager.initSynchronization();
        try {
            configCache.evictAfterCommit(CONFIG_KEY);

            List<TransactionSynchronization> synchronizations =
                    new ArrayList<>(TransactionSynchronizationManager.getSynchronizations());
            assertEquals(1, synchronizations.size());
            synchronizations.get(0).afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);

            verify(redisUtils, never()).delete(CACHE_KEY);
            verifyNoInteractions(taskScheduler);
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
}
