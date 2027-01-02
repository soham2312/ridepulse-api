package com.ridepulse.api.pipeline.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WritePipelineOrchestratorTest {

    static final class SampleContext extends BasePipelineContext<String> {
        final String payload;

        SampleContext(OperationType op, String payload) {
            super(op, "Bearer test");
            this.payload = payload;
            setCallerRiderId(42L);
        }
    }

    private static IPipelineStep<SampleContext> step(
            OperationType op,
            int order,
            java.util.function.Consumer<SampleContext> action
    ) {
        return new IPipelineStep<>() {
            @Override public Set<OperationType> supportedOperations() { return Set.of(op); }
            @Override public int order() { return order; }
            @Override public void execute(SampleContext context) { action.accept(context); }
        };
    }

    private static IContextFactory<String, SampleContext> contextFactory(OperationType op) {
        return new IContextFactory<>() {
            @Override public OperationType operationType() { return op; }
            @Override public SampleContext create(String command) { return new SampleContext(op, command); }
        };
    }

    @Test
    void executesStepsAndValidatorsInAscendingOrderAndCommitsTransaction() {
        RecordingTransactionManager txManager = new RecordingTransactionManager();
        List<String> executedOrder = new ArrayList<>();

        IValidator<SampleContext> secondValidator = new IValidator<>() {
            @Override public OperationType operationType() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return 20; }
            @Override public void validate(SampleContext ctx) { executedOrder.add("validator:20"); }
        };
        IValidator<SampleContext> firstValidator = new IValidator<>() {
            @Override public OperationType operationType() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return 10; }
            @Override public void validate(SampleContext ctx) { executedOrder.add("validator:10"); }
        };

        ValidatorFactory validatorFactory = new ValidatorFactory(
                List.<IValidator<?>>of(secondValidator, firstValidator)
        );
        ExecuteValidatorsStep executeValidatorsStep = new ExecuteValidatorsStep(validatorFactory);

        // Register steps intentionally out of order to prove PipelineStepFactory sorts by order()
        PipelineStepFactory stepFactory = new PipelineStepFactory(List.<IPipelineStep<?>>of(
                step(OperationType.CREATE_RIDE, PipelineOrder.WRITE_PRIMARY, ctx -> {
                    executedOrder.add("write:60");
                    ctx.setResult("saved:" + ctx.payload);
                }),
                executeValidatorsStep,
                step(OperationType.CREATE_RIDE, PipelineOrder.READ_DATA, ctx -> executedOrder.add("read:30")),
                step(OperationType.CREATE_RIDE, PipelineOrder.PROCESS, ctx -> executedOrder.add("process:50")),
                step(OperationType.CREATE_RIDE, PipelineOrder.BUILD_CONTEXT, ctx -> executedOrder.add("build:20"))
        ));

        WritePipelineOrchestrator orchestrator = new WritePipelineOrchestrator(
                List.<IContextFactory<?, ?>>of(contextFactory(OperationType.CREATE_RIDE)),
                stepFactory,
                txManager
        );

        String result = orchestrator.execute(OperationType.CREATE_RIDE, "ghats-run");

        assertEquals("saved:ghats-run", result);
        assertEquals(
                List.of("build:20", "read:30", "validator:10", "validator:20", "process:50", "write:60"),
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
        ExecuteValidatorsStep executeValidatorsStep = new ExecuteValidatorsStep(validatorFactory);

        PipelineStepFactory stepFactory = new PipelineStepFactory(List.<IPipelineStep<?>>of(
                step(OperationType.JOIN_RIDE, PipelineOrder.READ_DATA, ctx -> executedOrder.add("read:30")),
                executeValidatorsStep,
                step(OperationType.JOIN_RIDE, PipelineOrder.WRITE_PRIMARY, ctx -> executedOrder.add("write-never-runs"))
        ));

        WritePipelineOrchestrator orchestrator = new WritePipelineOrchestrator(
                List.<IContextFactory<?, ?>>of(contextFactory(OperationType.JOIN_RIDE)),
                stepFactory,
                txManager
        );

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> orchestrator.execute(OperationType.JOIN_RIDE, "ride-99")
        );

        assertEquals("Ride is not open for joining", ex.getMessage());
        assertEquals(List.of("read:30", "validator:fail"), executedOrder);
        assertEquals(1, txManager.beginCount());
        assertEquals(0, txManager.commitCount());
        assertEquals(1, txManager.rollbackCount());
    }

    @Test
    void rollsBackTransactionWhenFineGrainedWriteStepThrows() {
        RecordingTransactionManager txManager = new RecordingTransactionManager();
        List<String> executedOrder = new ArrayList<>();

        PipelineStepFactory stepFactory = new PipelineStepFactory(List.<IPipelineStep<?>>of(
                step(OperationType.LEAVE_RIDE, PipelineOrder.WRITE_PRIMARY, ctx -> executedOrder.add("write:table-a")),
                step(OperationType.LEAVE_RIDE, PipelineOrder.WRITE_SECONDARY, ctx -> {
                    executedOrder.add("write:table-b-fails");
                    throw new IllegalStateException("Simulated DB constraint failure");
                }),
                step(OperationType.LEAVE_RIDE, PipelineOrder.WRITE_TERTIARY, ctx -> executedOrder.add("write:table-c-never-runs"))
        ));

        WritePipelineOrchestrator orchestrator = new WritePipelineOrchestrator(
                List.<IContextFactory<?, ?>>of(contextFactory(OperationType.LEAVE_RIDE)),
                stepFactory,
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
