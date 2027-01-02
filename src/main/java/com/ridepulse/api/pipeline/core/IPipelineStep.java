package com.ridepulse.api.pipeline.core;

/**
 * Single focused step in a write pipeline.
 * Steps are composed in explicit order inside each {@link IWritePipeline#steps()}.
 */
@FunctionalInterface
public interface IPipelineStep<C extends BasePipelineContext<?>> {
    void execute(C context);
}
