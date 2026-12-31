package com.chenyie7.fox.framework.concurrent;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * {@link FoxTaskScheduler} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
class FoxTaskSchedulerTest {

    private ThreadPoolExecutor workerPool;

    private ScheduledExecutorService delayScheduler;

    private FoxTaskScheduler taskScheduler;

    @BeforeEach
    void setUp() {
        workerPool = mock(ThreadPoolExecutor.class);
        delayScheduler = mock(ScheduledExecutorService.class);
        taskScheduler = new FoxTaskScheduler(workerPool, delayScheduler);
    }

    @Test
    void shouldRejectNullConstructorArguments() {
        assertThrows(NullPointerException.class, () -> new FoxTaskScheduler(null, delayScheduler));
        assertThrows(NullPointerException.class, () -> new FoxTaskScheduler(workerPool, null));
    }

    @Test
    void shouldExecuteTaskOnWorkerPool() {
        Runnable task = () -> {
        };

        taskScheduler.execute(task);

        verify(workerPool).execute(task);
        verifyNoInteractions(delayScheduler);
    }

    @Test
    void shouldIgnoreNullTaskWhenExecuting() {
        taskScheduler.execute(null);

        verifyNoInteractions(workerPool, delayScheduler);
    }

    @Test
    void shouldIgnoreRejectionWhenExecuting() {
        Runnable task = () -> {
        };
        doThrow(new RejectedExecutionException("full")).when(workerPool).execute(task);

        assertDoesNotThrow(() -> taskScheduler.execute(task));
        verify(workerPool).execute(task);
    }

    @Test
    void shouldIgnoreNullTaskWhenScheduling() {
        taskScheduler.schedule(null, 500L);

        verifyNoInteractions(workerPool, delayScheduler);
    }

    @Test
    void shouldExecuteImmediatelyWhenDelayNotPositive() {
        Runnable task = () -> {
        };

        taskScheduler.schedule(task, 0L);
        taskScheduler.schedule(task, -1L);

        verify(workerPool, times(2)).execute(task);
        verifyNoInteractions(delayScheduler);
    }

    @Test
    void shouldDelegateDelayedTaskToSchedulerAndRunOnWorkerPoolWhenDue() {
        Runnable task = () -> {
        };
        ArgumentCaptor<Runnable> captor = ArgumentCaptor.forClass(Runnable.class);

        taskScheduler.schedule(task, 500L);

        verify(delayScheduler).schedule(captor.capture(), eq(500L), eq(TimeUnit.MILLISECONDS));
        verifyNoInteractions(workerPool);
        captor.getValue().run();
        verify(workerPool).execute(task);
    }

    @Test
    void shouldIgnoreRejectionWhenSchedulingDelayedTask() {
        Runnable task = () -> {
        };
        when(delayScheduler.schedule(any(Runnable.class), eq(500L), eq(TimeUnit.MILLISECONDS)))
                .thenThrow(new RejectedExecutionException("full"));

        assertDoesNotThrow(() -> taskScheduler.schedule(task, 500L));
    }

    @Test
    void shouldShutdownBothPoolsAndWaitTermination() throws Exception {
        when(workerPool.awaitTermination(10L, TimeUnit.SECONDS)).thenReturn(true);
        when(delayScheduler.awaitTermination(10L, TimeUnit.SECONDS)).thenReturn(true);

        taskScheduler.shutdown(10L);

        verify(delayScheduler).shutdown();
        verify(workerPool).shutdown();
        verify(workerPool).awaitTermination(10L, TimeUnit.SECONDS);
        verify(delayScheduler).awaitTermination(10L, TimeUnit.SECONDS);
        verify(workerPool, never()).shutdownNow();
        verify(delayScheduler, never()).shutdownNow();
    }

    @Test
    void shouldForceShutdownWhenAwaitTerminationTimesOut() throws Exception {
        when(workerPool.awaitTermination(10L, TimeUnit.SECONDS)).thenReturn(false);
        when(delayScheduler.awaitTermination(10L, TimeUnit.SECONDS)).thenReturn(false);

        taskScheduler.shutdown(10L);

        verify(workerPool).shutdownNow();
        verify(delayScheduler).shutdownNow();
    }

    @Test
    void shouldForceShutdownAndRestoreInterruptWhenInterrupted() throws Exception {
        when(workerPool.awaitTermination(10L, TimeUnit.SECONDS)).thenThrow(new InterruptedException("interrupted"));
        try {
            taskScheduler.shutdown(10L);

            assertTrue(Thread.currentThread().isInterrupted());
            verify(workerPool).shutdownNow();
            verify(delayScheduler).shutdownNow();
        } finally {
            Thread.interrupted();
        }
    }
}
