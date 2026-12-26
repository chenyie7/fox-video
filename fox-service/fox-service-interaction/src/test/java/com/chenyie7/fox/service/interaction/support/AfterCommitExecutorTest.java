package com.chenyie7.fox.service.interaction.support;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * AfterCommitExecutorTest。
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
    void shouldRunImmediatelyWhenNoTransaction() {
        AtomicInteger counter = new AtomicInteger();
        AfterCommitExecutor.execute(counter::incrementAndGet);
        assertEquals(1, counter.get());
    }

    @Test
    void shouldIgnoreNullAction() {
        TransactionSynchronizationManager.initSynchronization();
        AfterCommitExecutor.execute(null);
        assertEquals(0, TransactionSynchronizationManager.getSynchronizations().size());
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
}
