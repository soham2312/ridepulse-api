package com.ridepulse.api.pipeline.core;

import java.util.Set;

/**
 * Single focused, ordered step in a transactional write pipeline.
 * Discovered and sorted by {@link PipelineStepFactory} per {@link OperationType}.
 */
public interface IPipelineStep<C extends BasePipelineContext<?>> {

    Set<OperationType> supportedOperations();

    int order();

    void execute(C context);
}
