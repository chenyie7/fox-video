package com.chenyie7.fox.framework.transaction;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 编程式事务工具：基于 Spring Boot 自动配置的 {@link TransactionTemplate} 执行事务，
 * 支持事务开始前、提交后、事务结束后（提交或回滚）回调。
 * <p>
 * 提交后与事务结束后的回调在 {@link TransactionTemplate#execute} 返回后执行，此时 Spring 已完成
 * {@code cleanupAfterCompletion}（事务资源清理、数据库连接归还连接池），与
 * {@link TransactionSynchronization} 的 {@code afterCommit} / {@code afterCompletion} 执行时机不同。
 * <p>
 * 对于 {@code @Transactional} 声明的注解事务，可通过本类的静态方法
 * {@link #beforeCommit(Runnable)}、{@link #afterCommit(Runnable)}、{@link #afterCompletion(Runnable)}
 * 注册 TransactionSynchronization 回调；这些回调执行时数据库连接可能尚未归还连接池，只应执行轻量非数据库操作。
 * <p>
 * 编程式事务要求在调用时没有活动事务，若处于外层事务中会直接抛出 {@link IllegalStateException}，
 * 避免嵌套事务提前触发提交后/结束后回调。
 *
 * @author chenyie7
 * @since 2026-12-30
 */
@Slf4j
@Component
public class TransactionUtils {

    private final TransactionTemplate transactionTemplate;

    public TransactionUtils(TransactionTemplate transactionTemplate) {
        this.transactionTemplate = Objects.requireNonNull(
                transactionTemplate, "transactionTemplate must not be null");
    }

    /**
     * 在事务中执行有返回值的操作。
     *
     * @throws IllegalStateException 当前已存在活动事务时抛出，避免嵌套事务提前执行提交后/结束后回调
     */
    public <T> T execute(Supplier<T> action) {
        return execute(action, TransactionCallbacks.builder());
    }

    /**
     * 在事务中执行有返回值的操作，并按生命周期触发回调。
     *
     * @throws IllegalStateException 当前已存在活动事务时抛出，避免嵌套事务提前执行提交后/结束后回调
     */
    public <T> T execute(Supplier<T> action, TransactionCallbacks callbacks) {
        Objects.requireNonNull(action, "action must not be null");
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException(
                    "TransactionUtils.execute must not be called inside an active transaction");
        }
        TransactionCallbacks hooks = callbacks == null
                ? TransactionCallbacks.builder()
                : callbacks;
        if (hooks.beforeTransaction != null) {
            hooks.beforeTransaction.run();
        }
        boolean committed = false;
        try {
            T result = transactionTemplate.execute(status -> action.get());
            committed = true;
            if (hooks.afterCommit != null) {
                hooks.afterCommit.run();
            }
            return result;
        } finally {
            if (hooks.afterCompletion != null) {
                try {
                    hooks.afterCompletion.accept(committed);
                } catch (RuntimeException ex) {
                    log.error("事务 afterCompletion 回调执行失败, committed={}", committed, ex);
                }
            }
        }
    }

    /**
     * 在事务中执行无返回值的操作。
     */
    public void executeWithoutResult(Runnable action) {
        executeWithoutResult(action, TransactionCallbacks.builder());
    }

    /**
     * 在事务中执行无返回值的操作，并按生命周期触发回调。
     */
    public void executeWithoutResult(Runnable action, TransactionCallbacks callbacks) {
        Objects.requireNonNull(action, "action must not be null");
        execute(() -> {
            action.run();
            return null;
        }, callbacks);
    }

    /**
     * 在当前事务提交前执行指定动作；无活动事务时立即执行。
     */
    public static void beforeCommit(Runnable action) {
        if (action == null) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void beforeCommit(boolean readOnly) {
                    action.run();
                }
            });
            return;
        }
        action.run();
    }

    /**
     * 在当前事务提交后执行指定动作；无活动事务时立即执行。
     * <p>
     * 注意：该回调由 TransactionSynchronization 触发，执行时数据库连接可能尚未归还连接池，
     * 仅适合轻量非数据库操作；需要在连接归还后执行请使用编程式事务的 afterCommit 回调。
     */
    public static void afterCommit(Runnable action) {
        if (action == null) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
            return;
        }
        action.run();
    }

    /**
     * 在当前事务结束后（提交或回滚）执行指定动作；无活动事务时立即执行。
     */
    public static void afterCompletion(Runnable action) {
        if (action == null) {
            return;
        }
        afterCompletion(committed -> action.run());
    }

    /**
     * 在当前事务结束后（提交或回滚）执行指定动作，参数表示是否提交成功；无活动事务时以 {@code true} 立即执行。
     */
    public static void afterCompletion(Consumer<Boolean> action) {
        if (action == null) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    action.accept(status == TransactionSynchronization.STATUS_COMMITTED);
                }
            });
            return;
        }
        action.accept(true);
    }

    /**
     * 事务回调配置：事务开始前、提交后、事务结束后。
     */
    public static final class TransactionCallbacks {

        private Runnable beforeTransaction;

        private Runnable afterCommit;

        private Consumer<Boolean> afterCompletion;

        private TransactionCallbacks() {
        }

        public static TransactionCallbacks builder() {
            return new TransactionCallbacks();
        }

        /**
         * 事务开始前执行；若抛出异常则不开启事务，也不触发后续回调。
         */
        public TransactionCallbacks beforeTransaction(Runnable action) {
            this.beforeTransaction = action;
            return this;
        }

        /**
         * 事务提交成功且连接归还连接池后执行；回滚时不执行。
         */
        public TransactionCallbacks afterCommit(Runnable action) {
            this.afterCommit = action;
            return this;
        }

        /**
         * 事务结束（提交或回滚）且连接归还连接池后执行，参数为是否提交成功。
         */
        public TransactionCallbacks afterCompletion(Consumer<Boolean> action) {
            this.afterCompletion = action;
            return this;
        }
    }
}
