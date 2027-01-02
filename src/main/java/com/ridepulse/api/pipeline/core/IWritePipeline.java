package com.ridepulse.api.pipeline.core;

import java.util.List;

/**
 * Declarative write-pipeline definition for a single {@link OperationType}.
 * Owns both initial context creation and the exact ordered sequence of steps.
 *
 * @param <CMD> controller command input
 * @param <CTX> mutable pipeline context for this operation
 * @param <RES> final result returned to the controller
 */
public interface IWritePipeline<CMD, CTX extends BasePipelineContext<RES>, RES> {

    OperationType operationType();

    CTX initContext(CMD command);

    List<IPipelineStep<? super CTX>> steps();
}
