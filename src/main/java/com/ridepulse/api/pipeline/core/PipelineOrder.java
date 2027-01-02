package com.ridepulse.api.pipeline.core;

/**
 * Standard execution order constants for write pipeline steps.
 * Lower values execute first inside {@link WritePipelineOrchestrator}.
 */
public final class PipelineOrder {

    private PipelineOrder() {}

    public static final int AUTHENTICATE = 10;
    public static final int BUILD_CONTEXT = 20;
    public static final int READ_DATA = 30;
    public static final int VALIDATE = 40;
    public static final int PROCESS = 50;
    public static final int WRITE_PRIMARY = 60;
    public static final int WRITE_SECONDARY = 65;
    public static final int WRITE_TERTIARY = 70;
    public static final int WRITE_QUATERNARY = 75;
    public static final int WRITE_QUINARY = 80;
    public static final int ASSEMBLE_RESULT = 90;
}
