package com.chenyie7.fox.service.interaction.like.support;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * {@link AfterCommitExecutor} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
class AfterCommitExecutorTest {

    @AfterEach
    void tearDown() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void shouldRunImmediatelyWhenNoTransactionActive() {
        boolean[] executed = new boolean[1];

        AfterCommitExecutor.execute(() -> executed[0] = true);

        assertTrue(executed[0]);
    }

    @Test
    void shouldDeferActionUntilAfterCommitWhenSynchronizationActive() {
        TransactionSynchronizationManager.initSynchronization();
        boolean[] executed = new boolean[1];

        AfterCommitExecutor.execute(() -> executed[0] = true);

        assertFalse(executed[0]);
        for (TransactionSynchronization synchronization : TransactionSynchronizationManager.getSynchronizations()) {
            synchronization.afterCommit();
        }
        assertTrue(executed[0]);
    }

    @Test
    void shouldIgnoreNullAction() {
        TransactionSynchronizationManager.initSynchronization();

        assertDoesNotThrow(() -> AfterCommitExecutor.execute(null));
        assertTrue(TransactionSynchronizationManager.getSynchronizations().isEmpty());
    }
}
