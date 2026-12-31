package com.chenyie7.fox.framework.concurrent;

import jakarta.annotation.PreDestroy;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 项目级统一线程池配置，全项目异步/延迟任务统一通过 {@link FoxTaskScheduler} 提交。
 * <p>
 * 工作线程池使用显式 {@link ThreadPoolExecutor} 参数（核心/最大线程数、空闲存活时间、有界队列、命名线程工厂、拒绝策略）；
 * 延迟调度器使用显式 {@link ScheduledThreadPoolExecutor}（仅负责到期触发，任务交工作线程池执行；
 * 其内部 {@code DelayedWorkQueue} 为 JDK 无界延迟队列，当前仅承载低频缓存延迟删除任务，任务量极低可控）；
 * 应用关闭时由 {@link #shutdown()} 优雅关闭。禁止使用 {@code Executors.new*} 工厂方法。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
@Slf4j
@Configuration
public class ThreadPoolConfig {

    /**
     * 工作线程池核心线程数
     */
    public static final int WORKER_CORE_POOL_SIZE = 4;

    /**
     * 工作线程池最大线程数
     */
    public static final int WORKER_MAX_POOL_SIZE = 8;

    /**
     * 非核心线程空闲存活时间（秒）
     */
    public static final long WORKER_KEEP_ALIVE_SECONDS = 60L;

    /**
     * 工作线程池有界队列容量
     */
    public static final int WORKER_QUEUE_CAPACITY = 200;

    /**
     * 延迟调度线程数
     */
    public static final int DELAY_SCHEDULER_POOL_SIZE = 1;

    /**
     * 延迟调度线程空闲存活时间（秒）
     */
    public static final long DELAY_SCHEDULER_KEEP_ALIVE_SECONDS = 60L;

    /**
     * 工作线程名前缀
     */
    public static final String WORKER_THREAD_NAME_PREFIX = "fox-worker-";

    /**
     * 延迟调度线程名前缀
     */
    public static final String DELAY_SCHEDULER_THREAD_NAME_PREFIX = "fox-delay-";

    /**
     * 关闭时等待任务结束的最长时间（秒）
     */
    public static final long AWAIT_TERMINATION_SECONDS = 10L;

    /**
     * 统一任务调度器实例，用于 @PreDestroy 优雅关闭
     */
    private FoxTaskScheduler taskScheduler;

    /**
     * 创建项目统一任务调度器。
     */
    @Bean
    public FoxTaskScheduler foxTaskScheduler() {
        ThreadPoolExecutor workerPool = new ThreadPoolExecutor(
                WORKER_CORE_POOL_SIZE,
                WORKER_MAX_POOL_SIZE,
                WORKER_KEEP_ALIVE_SECONDS,
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(WORKER_QUEUE_CAPACITY),
                new NamedThreadFactory(WORKER_THREAD_NAME_PREFIX),
                new ThreadPoolExecutor.AbortPolicy());
        workerPool.allowCoreThreadTimeOut(true);

        ScheduledThreadPoolExecutor delayScheduler = new ScheduledThreadPoolExecutor(
                DELAY_SCHEDULER_POOL_SIZE,
                new NamedThreadFactory(DELAY_SCHEDULER_THREAD_NAME_PREFIX),
                new ThreadPoolExecutor.AbortPolicy());
        delayScheduler.setKeepAliveTime(DELAY_SCHEDULER_KEEP_ALIVE_SECONDS, TimeUnit.SECONDS);
        delayScheduler.allowCoreThreadTimeOut(true);
        delayScheduler.setRemoveOnCancelPolicy(true);
        delayScheduler.setExecuteExistingDelayedTasksAfterShutdownPolicy(false);
        delayScheduler.setContinueExistingPeriodicTasksAfterShutdownPolicy(false);

        taskScheduler = new FoxTaskScheduler(workerPool, delayScheduler);
        return taskScheduler;
    }

    /**
     * 应用关闭时优雅关闭统一线程池。
     */
    @PreDestroy
    public void shutdown() {
        if (taskScheduler != null) {
            taskScheduler.shutdown(AWAIT_TERMINATION_SECONDS);
        }
    }

    /**
     * 命名线程工厂：仅由统一线程池内部创建受管线程，线程名为前缀 + 递增序号，便于日志定位。
     */
    private static final class NamedThreadFactory implements ThreadFactory {

        /**
         * 线程名前缀
         */
        private final String namePrefix;

        /**
         * 线程序号计数器
         */
        private final AtomicInteger threadNumber = new AtomicInteger(1);

        private NamedThreadFactory(String namePrefix) {
            this.namePrefix = namePrefix;
        }

        @Override
        public Thread newThread(Runnable runnable) {
            // 受管线程由统一线程池创建并命名，不是业务代码裸建线程
            return new Thread(runnable, namePrefix + threadNumber.getAndIncrement());
        }
    }
}
