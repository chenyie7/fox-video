package com.chenyie7.fox.framework.concurrent;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * {@link ThreadPoolConfig} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
class ThreadPoolConfigTest {

    @Test
    void shouldCreateTaskSchedulerAndShutdownGracefully() {
        ThreadPoolConfig config = new ThreadPoolConfig();

        FoxTaskScheduler scheduler = config.foxTaskScheduler();

        assertNotNull(scheduler);
        assertTrue(ThreadPoolConfig.WORKER_CORE_POOL_SIZE <= ThreadPoolConfig.WORKER_MAX_POOL_SIZE);
        assertTrue(ThreadPoolConfig.WORKER_QUEUE_CAPACITY > 0);
        assertDoesNotThrow(() -> config.shutdown());
    }

    @Test
    void shouldIgnoreShutdownBeforeSchedulerCreated() {
        ThreadPoolConfig config = new ThreadPoolConfig();

        assertDoesNotThrow(config::shutdown);
    }
}
