package com.chenyie7.fox.framework.transaction;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 编程式事务工具：基于 Spring Boot 自动配置的 {@link TransactionTemplate} 执行事务，
 * 支持事务开始前、提交后、事务结束后（提交或回滚）回调。
 * <p>
 * 提交后与事务结束后的回调在 {@link TransactionTemplate#execute} 返回后执行，此时 Spring 已完成
 * {@code cleanupAfterCompletion}（事务资源清理、数据库连接归还连接池），与
 * {@link org.springframework.transaction.support.TransactionSynchronization} 的
 * {@code afterCommit} / {@code afterCompletion} 执行时机不同。
 *
 * @author chenyie7
 * @since 2026-12-30
 */
@Component
public class TransactionUtils {

    private final TransactionTemplate transactionTemplate;

    public TransactionUtils(TransactionTemplate transactionTemplate) {
        this.transactionTemplate = Objects.requireNonNull(
                transactionTemplate, "transactionTemplate must not be null");
    }

    /**
     * 在事务中执行有返回值的操作。
     */
    public <T> T execute(Supplier<T> action) {
        return execute(action, TransactionCallbacks.builder());
    }

    /**
     * 在事务中执行有返回值的操作，并按生命周期触发回调。
     */
    public <T> T execute(Supplier<T> action, TransactionCallbacks callbacks) {
        Objects.requireNonNull(action, "action must not be null");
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
                hooks.afterCompletion.accept(committed);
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
