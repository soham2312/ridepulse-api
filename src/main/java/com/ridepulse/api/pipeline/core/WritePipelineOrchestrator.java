package com.ridepulse.api.pipeline.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Central transactional orchestrator invoked by REST controllers for every {@link WriteOperation}.
 * Looks up the {@link IWritePipeline} registered for the {@link OperationType}, creates the initial
 * {@link BasePipelineContext}, and executes all declared steps in order inside a single atomic
 * database transaction. Any exception rolls back every write across all tables.
 */
@Service
public class WritePipelineOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(WritePipelineOrchestrator.class);

    private final Map<OperationType, IWritePipeline<?, ?, ?>> pipelineRegistry;
    private final TransactionTemplate writeTransactionTemplate;

    public WritePipelineOrchestrator(
            List<IWritePipeline<?, ?, ?>> pipelines,
            PlatformTransactionManager transactionManager
    ) {
        Map<OperationType, IWritePipeline<?, ?, ?>> map = new EnumMap<>(OperationType.class);
        if (pipelines != null) {
            for (IWritePipeline<?, ?, ?> pipeline : pipelines) {
                IWritePipeline<?, ?, ?> duplicate = map.put(pipeline.operationType(), pipeline);
                if (duplicate != null) {
                    throw new IllegalStateException(
                            "Duplicate write pipeline registered for operation: " + pipeline.operationType()
                    );
                }
            }
        }
        this.pipelineRegistry = map;

        TransactionTemplate tpl = new TransactionTemplate(transactionManager);
        tpl.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
        tpl.setReadOnly(false);
        this.writeTransactionTemplate = tpl;
    }

    @SuppressWarnings("unchecked")
    public <CMD, CTX extends BasePipelineContext<RES>, RES> RES execute(
            OperationType operationType,
            CMD command
    ) {
        IWritePipeline<CMD, CTX, RES> pipeline =
                (IWritePipeline<CMD, CTX, RES>) pipelineRegistry.get(operationType);
        if (pipeline == null) {
            throw new IllegalStateException("No write pipeline registered for operation: " + operationType);
        }

        long startedNs = System.nanoTime();
        return writeTransactionTemplate.execute(status -> {
            CTX context = pipeline.initContext(command);
            try {
                for (IPipelineStep<? super CTX> step : pipeline.steps()) {
                    step.execute(context);
                }
                long elapsedMs = (System.nanoTime() - startedNs) / 1_000_000L;
                log.debug(
                        "Write pipeline [{}] committed for rider={} in {} ms",
                        operationType,
                        context.callerRiderId(),
                        elapsedMs
                );
                return context.getResult();
            } catch (RuntimeException | Error ex) {
                status.setRollbackOnly();
                log.warn(
                        "Write pipeline [{}] rolled back for rider={}: {}",
                        operationType,
                        context.callerRiderId(),
                        ex.getMessage()
                );
                throw ex;
            }
        });
    }
}
