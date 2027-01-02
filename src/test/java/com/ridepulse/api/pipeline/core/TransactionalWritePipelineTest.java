package com.ridepulse.api.pipeline.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TransactionalWritePipelineTest {

    private static final class SampleRideWriteContext extends BasePipelineContext<String> {
        private final List<String> trace = new ArrayList<>();

        private SampleRideWriteContext() {
            super(OperationType.CREATE_RIDE, 7L);
        }

        void record(String event) {
            trace.add(event);
        }
    }

    @Test
    void executesStepsAndValidatorFactoryValidatorsInExactOrderAndCommitsAtomically() {
        RecordingTransactionManager txManager = new RecordingTransactionManager();

        // Register intentionally out-of-order beans to verify sorting by order()
        IPipelineStep<SampleRideWriteContext> persistStep = new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return PipelineStageOrder.PERSIST_WRITES; }
            @Override
            public void execute(SampleRideWriteContext ctx) {
                ctx.record("500:persist");
                ctx.setResult("RIDE_CREATED");
            }
        };

        IPipelineStep<SampleRideWriteContext> buildStep = new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return PipelineStageOrder.BUILD_CONTEXT; }
            @Override public void execute(SampleRideWriteContext ctx) { ctx.record("100:build"); }
        };

        IPipelineStep<SampleRideWriteContext> processStep = new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return PipelineStageOrder.PROCESS_AND_CALCULATE; }
            @Override public void execute(SampleRideWriteContext ctx) { ctx.record("400:process"); }
        };

        IPipelineStep<SampleRideWriteContext> fetchStep = new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return PipelineStageOrder.FETCH_DATA; }
            @Override public void execute(SampleRideWriteContext ctx) { ctx.record("200:fetch"); }
        };

        IValidator<SampleRideWriteContext> secondValidator = new IValidator<>() {
            @Override public OperationType supportedOperation() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return 20; }
            @Override public void validate(SampleRideWriteContext ctx) { ctx.record("300:validator-20"); }
        };

        IValidator<SampleRideWriteContext> firstValidator = new IValidator<>() {
            @Override public OperationType supportedOperation() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return 10; }
            @Override public void validate(SampleRideWriteContext ctx) { ctx.record("300:validator-10"); }
        };

        ValidatorFactory validatorFactory = new ValidatorFactory(
                List.<IValidator<?>>of(secondValidator, firstValidator)
        );
        TransactionalWritePipeline pipeline = new TransactionalWritePipeline(
                List.<IPipelineStep<?>>of(persistStep, buildStep, processStep, fetchStep),
                validatorFactory,
                txManager
        );

        SampleRideWriteContext ctx = new SampleRideWriteContext();
        String result = pipeline.execute(ctx);

        assertEquals("RIDE_CREATED", result);
        assertEquals(
                List.of(
                        "100:build",
                        "200:fetch",
                        "300:validator-10",
                        "300:validator-20",
                        "400:process",
                        "500:persist"
                ),
                ctx.trace
        );
        assertEquals(1, txManager.beginCount());
        assertEquals(1, txManager.commitCount());
        assertEquals(0, txManager.rollbackCount());
        assertFalse(txManager.lastReadOnly());
    }

    @Test
    void rollsBackEntireTransactionWhenAnyValidatorOrFineGrainedWriteFails() {
        RecordingTransactionManager txManager = new RecordingTransactionManager();

        IPipelineStep<SampleRideWriteContext> buildStep = new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return PipelineStageOrder.BUILD_CONTEXT; }
            @Override public void execute(SampleRideWriteContext ctx) { ctx.record("100:build"); }
        };

        IPipelineStep<SampleRideWriteContext> persistStep = new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return PipelineStageOrder.PERSIST_WRITES; }
            @Override
            public void execute(SampleRideWriteContext ctx) {
                ctx.record("500:persist-never-reached");
            }
        };

        IValidator<SampleRideWriteContext> failingValidator = new IValidator<>() {
            @Override public OperationType supportedOperation() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return 10; }
            @Override
            public void validate(SampleRideWriteContext ctx) {
                ctx.record("300:validator-fail");
                throw new IllegalArgumentException("Invalid stop timestamp");
            }
        };

        ValidatorFactory validatorFactory = new ValidatorFactory(
                List.<IValidator<?>>of(failingValidator)
        );
        TransactionalWritePipeline pipeline = new TransactionalWritePipeline(
                List.<IPipelineStep<?>>of(buildStep, persistStep),
                validatorFactory,
                txManager
        );

        SampleRideWriteContext ctx = new SampleRideWriteContext();
        assertThrows(IllegalArgumentException.class, () -> pipeline.execute(ctx));

        assertEquals(List.of("100:build", "300:validator-fail"), ctx.trace);
        assertEquals(1, txManager.beginCount());
        assertEquals(0, txManager.commitCount());
        assertEquals(1, txManager.rollbackCount());
    }
}
