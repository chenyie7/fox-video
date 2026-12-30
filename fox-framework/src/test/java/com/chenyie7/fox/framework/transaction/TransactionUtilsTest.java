package com.chenyie7.fox.framework.transaction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.chenyie7.fox.framework.transaction.TransactionUtils.TransactionCallbacks;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * TransactionUtilsTest。
 *
 * @author chenyie7
 * @since 2026-12-30
 */
class TransactionUtilsTest {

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
