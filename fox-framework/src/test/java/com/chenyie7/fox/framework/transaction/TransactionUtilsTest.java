package com.chenyie7.fox.framework.transaction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.chenyie7.fox.framework.transaction.TransactionUtils.TransactionCallbacks;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * TransactionUtilsTest。
 *
 * @author chenyie7
 * @since 2026-12-30
 */
class TransactionUtilsTest {

    @AfterEach
    void tearDown() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void shouldRunSynchronizationCallbacksImmediatelyWhenNoTransaction() {
        AtomicInteger counter = new AtomicInteger();
        AtomicBoolean committed = new AtomicBoolean();
        TransactionUtils.afterCommit(counter::incrementAndGet);
        TransactionUtils.beforeCommit(counter::incrementAndGet);
        TransactionUtils.afterCompletion(counter::incrementAndGet);
        TransactionUtils.afterCompletion(committed::set);

        assertEquals(3, counter.get());
        assertTrue(committed.get());
    }

    @Test
    void shouldIgnoreNullSynchronizationCallbacks() {
        TransactionSynchronizationManager.initSynchronization();

        TransactionUtils.afterCommit(null);
        TransactionUtils.beforeCommit(null);
        TransactionUtils.afterCompletion((Runnable) null);
        TransactionUtils.afterCompletion((java.util.function.Consumer<Boolean>) null);

        assertTrue(TransactionSynchronizationManager.getSynchronizations().isEmpty());
    }

    @Test
    void shouldDeferSynchronizationCallbacksUntilTransactionPhase() {
        TransactionSynchronizationManager.initSynchronization();
        AtomicInteger afterCommitCount = new AtomicInteger();
        AtomicInteger beforeCommitCount = new AtomicInteger();
        List<Boolean> completionStatuses = new ArrayList<>();
        TransactionUtils.afterCommit(afterCommitCount::incrementAndGet);
        TransactionUtils.beforeCommit(beforeCommitCount::incrementAndGet);
        TransactionUtils.afterCompletion(completionStatuses::add);

        assertEquals(0, afterCommitCount.get());
        assertEquals(0, beforeCommitCount.get());
        assertTrue(completionStatuses.isEmpty());
        List<TransactionSynchronization> synchronizations =
                new ArrayList<>(TransactionSynchronizationManager.getSynchronizations());
        assertEquals(3, synchronizations.size());
        synchronizations.get(0).afterCommit();
        synchronizations.get(1).beforeCommit(false);
        synchronizations.get(2).afterCompletion(TransactionSynchronization.STATUS_COMMITTED);
        synchronizations.get(2).afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);

        assertEquals(1, afterCommitCount.get());
        assertEquals(1, beforeCommitCount.get());
        assertEquals(2, completionStatuses.size());
        assertTrue(completionStatuses.get(0));
        assertFalse(completionStatuses.get(1));
    }

    @Test
    void shouldRunCallbacksAfterTransactionCleanupWhenCommit() {
        RecordingTransactionManager transactionManager = new RecordingTransactionManager();
        TransactionUtils transactionUtils = transactionUtils(transactionManager);
        TransactionCallbacks callbacks = TransactionCallbacks.builder()
                .beforeTransaction(() -> transactionManager.events.add("beforeTransaction"))
                .afterCommit(() -> transactionManager.events.add("afterCommit"))
                .afterCompletion(committed -> transactionManager.events.add("afterCompletion:" + committed));

        Integer result = transactionUtils.execute(() -> {
            transactionManager.events.add("action");
            return 1;
        }, callbacks);

        assertEquals(1, result);
        assertEquals(Arrays.asList(
                "beforeTransaction", "begin", "action", "commit", "cleanup",
                "afterCommit", "afterCompletion:true"), transactionManager.events);
    }

    @Test
    void shouldRollbackAndOnlyRunAfterCompletionWhenActionThrows() {
        RecordingTransactionManager transactionManager = new RecordingTransactionManager();
        TransactionUtils transactionUtils = transactionUtils(transactionManager);
        TransactionCallbacks callbacks = TransactionCallbacks.builder()
                .beforeTransaction(() -> transactionManager.events.add("beforeTransaction"))
                .afterCommit(() -> transactionManager.events.add("afterCommit"))
                .afterCompletion(committed -> transactionManager.events.add("afterCompletion:" + committed));

        assertThrows(IllegalStateException.class, () -> transactionUtils.execute(() -> {
            transactionManager.events.add("action");
            throw new IllegalStateException("boom");
        }, callbacks));

        assertEquals(Arrays.asList(
                "beforeTransaction", "begin", "action", "rollback", "cleanup",
                "afterCompletion:false"), transactionManager.events);
    }

    @Test
    void shouldNotStartTransactionWhenBeforeTransactionThrows() {
        RecordingTransactionManager transactionManager = new RecordingTransactionManager();
        TransactionUtils transactionUtils = transactionUtils(transactionManager);
        TransactionCallbacks callbacks = TransactionCallbacks.builder()
                .beforeTransaction(() -> {
                    transactionManager.events.add("beforeTransaction");
                    throw new IllegalStateException("before failed");
                })
                .afterCompletion(committed -> transactionManager.events.add("afterCompletion:" + committed));

        assertThrows(IllegalStateException.class, () -> transactionUtils.execute(
                () -> transactionManager.events.add("action"), callbacks));

        assertEquals(Arrays.asList("beforeTransaction"), transactionManager.events);
    }

    @Test
    void shouldRunAfterCompletionWhenAfterCommitThrows() {
        RecordingTransactionManager transactionManager = new RecordingTransactionManager();
        TransactionUtils transactionUtils = transactionUtils(transactionManager);
        TransactionCallbacks callbacks = TransactionCallbacks.builder()
                .afterCommit(() -> {
                    transactionManager.events.add("afterCommit");
                    throw new IllegalStateException("afterCommit failed");
                })
                .afterCompletion(committed -> transactionManager.events.add("afterCompletion:" + committed));

        assertThrows(IllegalStateException.class, () -> transactionUtils.execute(() -> {
            transactionManager.events.add("action");
            return 1;
        }, callbacks));

        assertEquals(Arrays.asList(
                "begin", "action", "commit", "cleanup", "afterCommit", "afterCompletion:true"),
                transactionManager.events);
    }

    @Test
    void shouldExecuteWithoutResultAndWithoutCallbacks() {
        RecordingTransactionManager transactionManager = new RecordingTransactionManager();
        TransactionUtils transactionUtils = transactionUtils(transactionManager);

        transactionUtils.executeWithoutResult(() -> transactionManager.events.add("action"));

        assertEquals(Arrays.asList("begin", "action", "commit", "cleanup"), transactionManager.events);
    }

    @Test
    void shouldAcceptNullCallbacks() {
        RecordingTransactionManager transactionManager = new RecordingTransactionManager();
        TransactionUtils transactionUtils = transactionUtils(transactionManager);

        Integer result = transactionUtils.execute(() -> {
            transactionManager.events.add("action");
            return 7;
        }, null);

        assertEquals(7, result);
        assertEquals(Arrays.asList("begin", "action", "commit", "cleanup"), transactionManager.events);
    }

    @Test
    void shouldFailFastWhenCalledInsideActiveTransaction() {
        RecordingTransactionManager transactionManager = new RecordingTransactionManager();
        TransactionUtils transactionUtils = transactionUtils(transactionManager);
        TransactionTemplate outerTemplate = new TransactionTemplate(transactionManager);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> outerTemplate.execute(status -> {
                    transactionManager.events.add("outerAction");
                    transactionUtils.execute(() -> {
                        transactionManager.events.add("innerAction");
                        return 1;
                    });
                    return null;
                }));

        assertTrue(ex.getMessage().contains("active transaction"));
        assertEquals(Arrays.asList("begin", "outerAction", "rollback", "cleanup"),
                transactionManager.events);
    }

    @Test
    void shouldKeepOriginalExceptionWhenAfterCompletionThrows() {
        RecordingTransactionManager transactionManager = new RecordingTransactionManager();
        TransactionUtils transactionUtils = transactionUtils(transactionManager);
        TransactionCallbacks callbacks = TransactionCallbacks.builder()
                .afterCompletion(committed -> {
                    throw new IllegalStateException("afterCompletion failed");
                });

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> transactionUtils.execute(() -> {
                    transactionManager.events.add("action");
                    throw new IllegalArgumentException("action failed");
                }, callbacks));

        assertEquals("action failed", ex.getMessage());
        assertEquals(Arrays.asList("begin", "action", "rollback", "cleanup"),
                transactionManager.events);
    }

    private TransactionUtils transactionUtils(RecordingTransactionManager transactionManager) {
        return new TransactionUtils(new TransactionTemplate(transactionManager));
    }

    private static final class RecordingTransactionManager extends AbstractPlatformTransactionManager {

        private final List<String> events = new ArrayList<>();

        @Override
        protected Object doGetTransaction() {
            return new Object();
        }

        @Override
        protected void doBegin(Object transaction, TransactionDefinition definition) {
            events.add("begin");
        }

        @Override
        protected void doCommit(DefaultTransactionStatus status) {
            events.add("commit");
        }

        @Override
        protected void doRollback(DefaultTransactionStatus status) {
            events.add("rollback");
        }

        @Override
        protected void doCleanupAfterCompletion(Object transaction) {
            events.add("cleanup");
        }
    }
}
