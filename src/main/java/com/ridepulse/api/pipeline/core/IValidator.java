package com.ridepulse.api.pipeline.core;

/**
 * Pluggable, ordered business validator for a specific write {@link OperationType}.
 * Resolved and executed in ascending {@link #order()} by {@link ValidatorFactory}.
 *
 * @param <C> concrete {@link BasePipelineContext} for the operation
 */
public interface IValidator<C extends BasePipelineContext<?>> {

    OperationType supportedOperation();

    int order();

    void validate(C context);
}
