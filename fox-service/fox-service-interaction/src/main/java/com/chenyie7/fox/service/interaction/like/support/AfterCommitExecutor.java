package com.chenyie7.fox.service.interaction.like.support;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 事务提交后执行回调；无事务时立即执行。
 *
 * @author chenyie7
 * @since 2026-12-27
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
}
