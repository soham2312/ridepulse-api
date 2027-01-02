package com.ridepulse.api.pipeline.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WritePipelineOrchestratorTest {

    static final class SampleContext extends BasePipelineContext<String> {
        final String payload;
        final List<String> trace = new ArrayList<>();

        SampleContext(String payload) {
            super(OperationType.CREATE_RIDE, "Bearer test");
            this.payload = payload;
            setCallerRiderId(42L);
        }
    }

    @Test
    void executesStepsAndOrderedValidatorsInExactSequenceAndCommitsTransaction() {
        RecordingTransactionManager txManager = new RecordingTransactionManager();
        List<String> executedOrder = new ArrayList<>();

        IValidator<SampleContext> secondValidator = new IValidator<>() {
            @Override public OperationType operationType() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return 20; }
            @Override
            public void validate(SampleContext ctx) {
                executedOrder.add("validator:20");
                ctx.trace.add("validator:20");
            }
        };

        IValidator<SampleContext> firstValidator = new IValidator<>() {
            @Override public OperationType operationType() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return 10; }
            @Override
            public void validate(SampleContext ctx) {
                executedOrder.add("validator:10");
                ctx.trace.add("validator:10");
            }
        };

        ValidatorFactory validatorFactory = new ValidatorFactory(
                List.<IValidator<?>>of(secondValidator, firstValidator)
        );
        ValidationStep validationStep = new ValidationStep(validatorFactory);

        IWritePipeline<String, SampleContext, String> pipeline = new IWritePipeline<>() {
            @Override
            public OperationType operationType() {
                return OperationType.CREATE_RIDE;
            }

            @Override
            public SampleContext initContext(String command) {
                return new SampleContext(command);
            }

            @Override
            public List<IPipelineStep<? super SampleContext>> steps() {
                return List.of(
                        ctx -> executedOrder.add("build"),
                        ctx -> executedOrder.add("fetch"),
                        validationStep,
                        ctx -> executedOrder.add("calculate"),
                        ctx -> {
                            executedOrder.add("persist");
                            ctx.setResult("saved:" + ctx.payload);
                        }
                );
            }
        };

        WritePipelineOrchestrator orchestrator = new WritePipelineOrchestrator(
                List.<IWritePipeline<?, ?, ?>>of(pipeline),
                txManager
        );

        String result = orchestrator.execute(OperationType.CREATE_RIDE, "ghats-run");

        assertEquals("saved:ghats-run", result);
        assertEquals(
                List.of("build", "fetch", "validator:10", "validator:20", "calculate", "persist"),
                executedOrder
        );
        assertEquals(1, txManager.beginCount());
        assertEquals(1, txManager.commitCount());
        assertEquals(0, txManager.rollbackCount());
    }

    @Test
    void rollsBackTransactionAndStopsPipelineWhenValidationFails() {
        RecordingTransactionManager txManager = new RecordingTransactionManager();
        List<String> executedOrder = new ArrayList<>();

        IValidator<SampleContext> failingValidator = new IValidator<>() {
            @Override public OperationType operationType() { return OperationType.JOIN_RIDE; }
            @Override public int order() { return 10; }
            @Override
            public void validate(SampleContext ctx) {
                executedOrder.add("validator:fail");
                throw new IllegalArgumentException("Ride is not open for joining");
            }
        };

        ValidatorFactory validatorFactory = new ValidatorFactory(List.<IValidator<?>>of(failingValidator));
        ValidationStep validationStep = new ValidationStep(validatorFactory);

        IWritePipeline<String, SampleContext, String> pipeline = new IWritePipeline<>() {
            @Override
            public OperationType operationType() {
                return OperationType.JOIN_RIDE;
            }

            @Override
            public SampleContext initContext(String command) {
                return new SampleContext(command);
            }

            @Override
            public List<IPipelineStep<? super SampleContext>> steps() {
                return List.of(
                        ctx -> executedOrder.add("fetch"),
                        validationStep,
                        ctx -> executedOrder.add("persist-should-not-run")
                );
            }
        };

        WritePipelineOrchestrator orchestrator = new WritePipelineOrchestrator(
                List.<IWritePipeline<?, ?, ?>>of(pipeline),
                txManager
        );

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> orchestrator.execute(OperationType.JOIN_RIDE, "ride-99")
        );

        assertEquals("Ride is not open for joining", ex.getMessage());
        assertEquals(List.of("fetch", "validator:fail"), executedOrder);
        assertEquals(1, txManager.beginCount());
        assertEquals(0, txManager.commitCount());
        assertEquals(1, txManager.rollbackCount());
    }

    @Test
    void rollsBackTransactionWhenFineGrainedWriteStepThrows() {
        RecordingTransactionManager txManager = new RecordingTransactionManager();
        List<String> executedOrder = new ArrayList<>();

        IWritePipeline<String, SampleContext, String> pipeline = new IWritePipeline<>() {
            @Override
            public OperationType operationType() {
                return OperationType.LEAVE_RIDE;
            }

            @Override
            public SampleContext initContext(String command) {
                return new SampleContext(command);
            }

            @Override
            public List<IPipelineStep<? super SampleContext>> steps() {
                return List.of(
                        ctx -> executedOrder.add("write:table-a"),
                        ctx -> {
                            executedOrder.add("write:table-b-fails");
                            throw new IllegalStateException("Simulated DB constraint failure");
                        },
                        ctx -> executedOrder.add("write:table-c-never-runs")
                );
            }
        };

        WritePipelineOrchestrator orchestrator = new WritePipelineOrchestrator(
                List.<IWritePipeline<?, ?, ?>>of(pipeline),
                txManager
        );

        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                () -> orchestrator.execute(OperationType.LEAVE_RIDE, "ride-7")
        );

        assertEquals("Simulated DB constraint failure", ex.getMessage());
        assertEquals(List.of("write:table-a", "write:table-b-fails"), executedOrder);
        assertEquals(1, txManager.beginCount());
        assertEquals(0, txManager.commitCount());
        assertEquals(1, txManager.rollbackCount());
    }
}
