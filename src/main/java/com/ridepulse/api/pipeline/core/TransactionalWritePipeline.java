package com.ridepulse.api.pipeline.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Executes all ordered {@link IPipelineStep}s and {@link ValidatorFactory}-resolved
 * {@link IValidator}s for a write {@link OperationType} inside a single atomic
 * read-write database transaction. Any failure at any step or validator marks the
 * transaction rollback-only and rolls back every database mutation.
 */
@Component
public class TransactionalWritePipeline {

    private static final Logger log = LoggerFactory.getLogger(TransactionalWritePipeline.class);

    private final Map<OperationType, List<IPipelineStep<?>>> stepsByOperation;
    private final ValidatorFactory validatorFactory;
    private final TransactionTemplate writeTransactionTemplate;

    public TransactionalWritePipeline(
            List<IPipelineStep<?>> steps,
            ValidatorFactory validatorFactory,
            PlatformTransactionManager transactionManager
    ) {
        Map<OperationType, List<IPipelineStep<?>>> grouped = new EnumMap<>(OperationType.class);
        if (steps != null) {
            steps.stream()
                    .sorted(Comparator.comparingInt(IPipelineStep::order))
                    .collect(Collectors.groupingBy(
                            IPipelineStep::supportedOperation,
                            () -> new EnumMap<>(OperationType.class),
                            Collectors.toList()
                    ))
                    .forEach((op, list) -> grouped.put(op, List.copyOf(list)));
        }
        this.stepsByOperation = grouped;
        this.validatorFactory = validatorFactory;

        TransactionTemplate tpl = new TransactionTemplate(transactionManager);
        tpl.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
        tpl.setReadOnly(false);
        this.writeTransactionTemplate = tpl;
    }

    @SuppressWarnings("unchecked")
    public <R, C extends BasePipelineContext<R>> R execute(C initialContext) {
        OperationType op = initialContext.operationType();
        List<IPipelineStep<C>> orderedSteps =
                (List<IPipelineStep<C>>) (List<?>) stepsByOperation.getOrDefault(op, List.of());
        if (orderedSteps.isEmpty()) {
            throw new IllegalStateException("No pipeline steps registered for operation: " + op);
        }

        long startedNs = System.nanoTime();
        return writeTransactionTemplate.execute(status -> {
            try {
                boolean validatorsExecuted = false;
                for (IPipelineStep<C> step : orderedSteps) {
                    if (!validatorsExecuted && step.order() >= PipelineStageOrder.VALIDATE) {
                        validatorFactory.validateAll(initialContext);
                        validatorsExecuted = true;
                    }
                    step.execute(initialContext);
                }
                if (!validatorsExecuted) {
                    validatorFactory.validateAll(initialContext);
                }

                long elapsedMs = (System.nanoTime() - startedNs) / 1_000_000L;
                log.debug(
                        "Write pipeline [{}] committed for rider={} in {} ms",
                        op,
                        initialContext.callerRiderId(),
                        elapsedMs
                );
                return initialContext.result();
            } catch (RuntimeException | Error ex) {
                status.setRollbackOnly();
                log.warn(
                        "Write pipeline [{}] rolled back transaction for rider={}: {}",
                        op,
                        initialContext.callerRiderId(),
                        ex.getMessage()
                );
                throw ex;
            }
        });
    }
}
