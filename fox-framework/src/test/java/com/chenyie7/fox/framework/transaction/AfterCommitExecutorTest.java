package com.chenyie7.fox.framework.transaction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * AfterCommitExecutorTest。
 *
 * @author chenyie7
 * @since 2026-12-30
 */
class AfterCommitExecutorTest {

    @AfterEach
    void tearDown() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void shouldRunImmediatelyWhenNoTransaction() {
        AtomicInteger counter = new AtomicInteger();
        AtomicBoolean committed = new AtomicBoolean();
        AfterCommitExecutor.execute(counter::incrementAndGet);
        AfterCommitExecutor.executeBeforeCommit(counter::incrementAndGet);
        AfterCommitExecutor.executeAfterCompletion(counter::incrementAndGet);
        AfterCommitExecutor.executeAfterCompletion(committed::set);

        assertEquals(3, counter.get());
        assertTrue(committed.get());
    }

    @Test
    void shouldIgnoreNullActions() {
        TransactionSynchronizationManager.initSynchronization();

        AfterCommitExecutor.execute(null);
        AfterCommitExecutor.executeBeforeCommit(null);
        AfterCommitExecutor.executeAfterCompletion((Runnable) null);
        AfterCommitExecutor.executeAfterCompletion((java.util.function.Consumer<Boolean>) null);

        assertTrue(TransactionSynchronizationManager.getSynchronizations().isEmpty());
    }

    @Test
    void shouldRunOnlyAfterTransactionCommitWhenSynchronizationActive() {
        TransactionSynchronizationManager.initSynchronization();
        AtomicInteger counter = new AtomicInteger();
        AfterCommitExecutor.execute(counter::incrementAndGet);

        assertEquals(0, counter.get());
        List<TransactionSynchronization> synchronizations =
                new ArrayList<>(TransactionSynchronizationManager.getSynchronizations());
        assertEquals(1, synchronizations.size());
        synchronizations.get(0).afterCommit();
        assertEquals(1, counter.get());
    }

    @Test
    void shouldRunOnlyBeforeCommitWhenSynchronizationActive() {
        TransactionSynchronizationManager.initSynchronization();
        AtomicInteger counter = new AtomicInteger();
        AfterCommitExecutor.executeBeforeCommit(counter::incrementAndGet);

        assertEquals(0, counter.get());
        List<TransactionSynchronization> synchronizations =
                new ArrayList<>(TransactionSynchronizationManager.getSynchronizations());
        assertEquals(1, synchronizations.size());
        synchronizations.get(0).beforeCommit(false);
        assertEquals(1, counter.get());
    }

    @Test
    void shouldPassCommitStatusToAfterCompletionAction() {
        TransactionSynchronizationManager.initSynchronization();
        List<Boolean> statuses = new ArrayList<>();
        AfterCommitExecutor.executeAfterCompletion(statuses::add);

        assertTrue(statuses.isEmpty());
        List<TransactionSynchronization> synchronizations =
                new ArrayList<>(TransactionSynchronizationManager.getSynchronizations());
        assertEquals(1, synchronizations.size());
        synchronizations.get(0).afterCompletion(TransactionSynchronization.STATUS_COMMITTED);
        synchronizations.get(0).afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);

        assertEquals(2, statuses.size());
        assertTrue(statuses.get(0));
        assertFalse(statuses.get(1));
    }
}
