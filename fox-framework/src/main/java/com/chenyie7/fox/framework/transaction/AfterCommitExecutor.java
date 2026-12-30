package com.chenyie7.fox.framework.transaction;

import java.util.function.Consumer;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 注解事务（{@code @Transactional}）下的回调注册工具；无活动事务时立即执行。
 * <p>
 * 注意：Spring 在 {@code triggerAfterCommit} / {@code triggerAfterCompletion} 之后才执行
 * {@code cleanupAfterCompletion} 归还数据库连接，因此本类注册的回调执行时数据库连接可能仍绑定在当前线程。
 * 回调中只应执行轻量、非数据库操作；需要确保数据库连接已归还连接池后再执行回调时，请使用
 * {@link TransactionUtils} 编程式事务。
 *
 * @author chenyie7
 * @since 2026-12-30
 */
public final class AfterCommitExecutor {

    private AfterCommitExecutor() {
    }

    /**
     * 在当前事务提交后执行指定动作；无活动事务时立即执行。
     */
    public static void execute(Runnable action) {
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
     * 在当前事务提交前执行指定动作；无活动事务时立即执行。
     */
    public static void executeBeforeCommit(Runnable action) {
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
     * 在当前事务结束后（提交或回滚）执行指定动作；无活动事务时立即执行。
     */
    public static void executeAfterCompletion(Runnable action) {
        if (action == null) {
            return;
        }
        executeAfterCompletion(committed -> action.run());
    }

    /**
     * 在当前事务结束后（提交或回滚）执行指定动作，参数表示是否提交成功；无活动事务时以 {@code true} 立即执行。
     */
    public static void executeAfterCompletion(Consumer<Boolean> action) {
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
}
