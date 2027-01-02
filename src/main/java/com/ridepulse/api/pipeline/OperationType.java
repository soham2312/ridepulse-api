package com.ridepulse.api.pipeline;

/**
 * Classifies every backend endpoint pipeline by its database transaction semantics.
 */
public enum OperationType {
    /**
     * Executes inside a read-only database transaction ({@code readOnly = true}),
     * providing a consistent multi-query snapshot without acquiring write locks.
     */
    READ_ONLY,

    /**
     * Executes inside an atomic read-write database transaction ({@code PROPAGATION_REQUIRED}).
     * Any runtime or application exception marks the transaction rollback-only and rolls back
     * all mutations across every table touched during the pipeline step.
     */
    WRITE_TRANSACTIONAL,

    /**
     * Diagnostic/health probe that inspects connectivity directly without failing
     * through the transactional boundary when the database is unreachable.
     */
    DIAGNOSTIC
}
