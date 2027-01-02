package com.ridepulse.api.pipeline.core;

import java.util.Objects;

/**
 * Base mutable context created from the initial write request and progressively enriched
 * through context-building, data-fetching, validation, calculation, and persistence steps.
 *
 * @param <R> final domain/DTO result produced by the write pipeline
 */
public abstract class BasePipelineContext<R> {

    private final OperationType operationType;
    private final Long callerRiderId;
    private R result;

    protected BasePipelineContext(OperationType operationType, Long callerRiderId) {
        this.operationType = Objects.requireNonNull(operationType, "operationType");
        this.callerRiderId = callerRiderId;
    }

    public OperationType operationType() {
        return operationType;
    }

    public Long callerRiderId() {
        return callerRiderId;
    }

    public R result() {
        return result;
    }

    public void setResult(R result) {
        this.result = result;
    }
}
