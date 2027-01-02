package com.ridepulse.api.pipeline.core;

/**
 * Pluggable, ordered validator for a write {@link OperationType}.
 * Resolved and executed in ascending {@link #order()} by {@link ValidatorFactory}.
 */
public interface IValidator<C extends BasePipelineContext<?>> {

    OperationType operationType();

    int order();

    void validate(C context);
}
