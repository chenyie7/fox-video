package com.chenyie7.fox.framework.concurrent;

import java.util.Objects;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;

/**
 * 项目统一异步任务调度入口：即时任务提交到有界工作线程池，延迟任务由延迟调度线程在到期后转交工作线程池执行。
 * <p>
 * 业务模块通过依赖注入使用本类提交异步/延迟任务，禁止自行创建线程池或线程。
 * 线程池由 {@link ThreadPoolConfig} 统一创建并管理生命周期，任务被拒绝时只记 warn 不抛异常，避免阻断主流程。
 * 延迟调度器使用 JDK {@code ScheduledThreadPoolExecutor}（内部 {@code DelayedWorkQueue} 无界），
 * 当前延迟任务仅用于低频的缓存延迟二次删除，任务量极低可控。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
@Slf4j
public class FoxTaskScheduler {

    /**
     * 执行即时任务的工作线程池（有界队列）
     */
    private final ThreadPoolExecutor workerPool;

    /**
     * 延迟调度器：仅负责在延迟到期后把任务转交给工作线程池
     */
    private final ScheduledExecutorService delayScheduler;

    public FoxTaskScheduler(ThreadPoolExecutor workerPool, ScheduledExecutorService delayScheduler) {
        this.workerPool = Objects.requireNonNull(workerPool, "workerPool 不能为空");
        this.delayScheduler = Objects.requireNonNull(delayScheduler, "delayScheduler 不能为空");
    }

    /**
     * 提交即时任务到工作线程池；任务为空时忽略，线程池拒绝时记 warn。
     */
    public void execute(Runnable task) {
        if (task == null) {
            return;
        }
        try {
            workerPool.execute(task);
        } catch (RejectedExecutionException ex) {
            log.warn("统一线程池拒绝执行任务, error={}", ex.getMessage());
        }
    }

    /**
     * 延迟提交任务：延迟时间不大于 0 时立即执行；到期后任务转交工作线程池执行。
     */
    public void schedule(Runnable task, long delayMillis) {
        if (task == null) {
            return;
        }
        if (delayMillis <= 0L) {
            execute(task);
            return;
        }
        try {
            delayScheduler.schedule(() -> execute(task), delayMillis, TimeUnit.MILLISECONDS);
        } catch (RejectedExecutionException ex) {
            log.warn("统一线程池拒绝调度延迟任务, delayMillis={}, error={}", delayMillis, ex.getMessage());
        }
    }

    /**
     * 优雅关闭：停止接收新任务，等待已提交任务在限定时间内执行完毕，超时后强制关闭。
     */
    public void shutdown(long awaitTerminationSeconds) {
        delayScheduler.shutdown();
        workerPool.shutdown();
        try {
            if (!workerPool.awaitTermination(awaitTerminationSeconds, TimeUnit.SECONDS)) {
                log.warn("统一线程池工作线程未在 {} 秒内结束，强制关闭", awaitTerminationSeconds);
                workerPool.shutdownNow();
            }
            if (!delayScheduler.awaitTermination(awaitTerminationSeconds, TimeUnit.SECONDS)) {
                log.warn("统一线程池延迟调度线程未在 {} 秒内结束，强制关闭", awaitTerminationSeconds);
                delayScheduler.shutdownNow();
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            workerPool.shutdownNow();
            delayScheduler.shutdownNow();
        }
    }
}
