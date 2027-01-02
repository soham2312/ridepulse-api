package com.ridepulse.api.pipeline.core;

/**
 * Canonical execution order constants for write-pipeline steps.
 */
public final class PipelineStageOrder {

    /** Step 1: Enrich & normalize initial request fields on the pipeline context. */
    public static final int BUILD_CONTEXT = 100;

    /** Step 2: Fetch required existing database entities/counts onto the pipeline context. */
    public static final int FETCH_DATA = 200;

    /** Step 3: Run all ordered {@link IValidator} beans resolved via {@link ValidatorFactory}. */
    public static final int VALIDATE = 300;

    /** Step 4: Perform domain calculations, coordinate defaults, slug generation & command assembly. */
    public static final int PROCESS_AND_CALCULATE = 400;

    /** Step 5: Execute fine-grained repository writes across tables and populate the context result. */
    public static final int PERSIST_WRITES = 500;

    private PipelineStageOrder() {}
}
