package com.ridepulse.api.pipeline.core;

import java.util.Objects;

/**
 * Base mutable pipeline context created at the start of a write {@link OperationType}
 * and enriched step-by-step across auth, context building, data fetching, validation,
 * calculation, and fine-grained persistence.
 *
 * @param <R> final result returned by the write pipeline
 */
public abstract class BasePipelineContext<R> {

    private final OperationType operationType;
    private final String authHeader;
    private Long callerRiderId;
    private R result;

    protected BasePipelineContext(OperationType operationType, String authHeader) {
        this.operationType = Objects.requireNonNull(operationType, "operationType");
        this.authHeader = authHeader;
    }

    public OperationType operationType() {
        return operationType;
    }

    public String authHeader() {
        return authHeader;
    }

    public Long callerRiderId() {
        return callerRiderId;
    }

    public void setCallerRiderId(Long callerRiderId) {
        this.callerRiderId = callerRiderId;
    }

    public R getResult() {
        return result;
    }

    public void setResult(R result) {
        this.result = result;
    }
}
