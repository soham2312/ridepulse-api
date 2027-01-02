package com.ridepulse.api.pipeline.core;

/**
 * Creates the initial {@link BasePipelineContext} for a specific write {@link OperationType}.
 */
public interface IContextFactory<CMD, CTX extends BasePipelineContext<?>> {

    OperationType operationType();

    CTX create(CMD command);
}
