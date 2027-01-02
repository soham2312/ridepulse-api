package com.ridepulse.api.pipeline.core;

import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Lightweight in-memory {@link org.springframework.transaction.PlatformTransactionManager}
 * for unit tests that records commit/rollback counts without requiring a live JDBC DataSource.
 */
public class RecordingTransactionManager extends AbstractPlatformTransactionManager {

    private final AtomicInteger beginCount = new AtomicInteger();
    private final AtomicInteger commitCount = new AtomicInteger();
    private final AtomicInteger rollbackCount = new AtomicInteger();

    @Override
    protected Object doGetTransaction() throws TransactionException {
        return new Object();
    }

    @Override
    protected void doBegin(Object transaction, TransactionDefinition definition) throws TransactionException {
        beginCount.incrementAndGet();
    }

    @Override
    protected void doCommit(DefaultTransactionStatus status) throws TransactionException {
        commitCount.incrementAndGet();
    }

    @Override
    protected void doRollback(DefaultTransactionStatus status) throws TransactionException {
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
}
