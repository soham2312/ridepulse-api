package com.ridepulse.api.pipeline.core;

/**
 * Ordered execution unit inside a transactional write pipeline
 * (context enrichment, data fetching, processing/calculation, or fine-grained persistence).
 *
 * @param <C> concrete {@link BasePipelineContext} for the operation
 */
public interface IPipelineStep<C extends BasePipelineContext<?>> {

    OperationType supportedOperation();

    int order();

    void execute(C context);
}
