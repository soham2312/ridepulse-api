package com.ridepulse.api.pipeline;

import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Lightweight in-memory {@link AbstractPlatformTransactionManager} for unit and slice tests
 * that records transaction begins, commits, rollbacks, and read-only flags without requiring JDBC.
 */
public class RecordingTransactionManager extends AbstractPlatformTransactionManager {

    private final AtomicInteger beginCount = new AtomicInteger();
    private final AtomicInteger commitCount = new AtomicInteger();
    private final AtomicInteger rollbackCount = new AtomicInteger();
    private final AtomicBoolean lastReadOnly = new AtomicBoolean();

    @Override
    protected Object doGetTransaction() {
        return new Object();
    }

    @Override
    protected void doBegin(Object transaction, TransactionDefinition definition) {
        beginCount.incrementAndGet();
        lastReadOnly.set(definition.isReadOnly());
    }

    @Override
    protected void doCommit(DefaultTransactionStatus status) {
        commitCount.incrementAndGet();
    }

    @Override
    protected void doRollback(DefaultTransactionStatus status) {
        rollbackCount.incrementAndGet();
    }

    public int beginCount() {
        return beginCount.get();
    }

    public int commitCount() {
        return commitCount.get();
    }

    public int rollbackCount() {
        return rollbackCount.get();
    }

    public boolean lastReadOnly() {
        return lastReadOnly.get();
    }
}
