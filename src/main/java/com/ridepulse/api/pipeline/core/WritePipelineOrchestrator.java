package com.ridepulse.api.pipeline.core;

import com.ridepulse.api.event.PipelineCommittedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Central transactional orchestrator invoked by REST controllers for every {@link WriteOperation}.
 * Creates the initial context via {@link IContextFactory}, resolves all ordered {@link IPipelineStep}s
 * via {@link PipelineStepFactory}, and executes them inside a single atomic database transaction.
 * Any exception rolls back every write across all tables.
 */
@Service
public class WritePipelineOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(WritePipelineOrchestrator.class);

    private final Map<OperationType, IContextFactory<?, ?>> contextFactoryRegistry;
    private final PipelineStepFactory stepFactory;
    private final TransactionTemplate writeTransactionTemplate;
    private final ApplicationEventPublisher eventPublisher;

    public WritePipelineOrchestrator(
            List<IContextFactory<?, ?>> contextFactories,
            PipelineStepFactory stepFactory,
            PlatformTransactionManager transactionManager
    ) {
        this(contextFactories, stepFactory, transactionManager, null);
    }

    @Autowired
    public WritePipelineOrchestrator(
            List<IContextFactory<?, ?>> contextFactories,
            PipelineStepFactory stepFactory,
            PlatformTransactionManager transactionManager,
            ApplicationEventPublisher eventPublisher
    ) {
        Map<OperationType, IContextFactory<?, ?>> map = new EnumMap<>(OperationType.class);
        if (contextFactories != null) {
            for (IContextFactory<?, ?> factory : contextFactories) {
                IContextFactory<?, ?> duplicate = map.put(factory.operationType(), factory);
                if (duplicate != null) {
                    throw new IllegalStateException(
                            "Duplicate context factory registered for operation: " + factory.operationType()
                    );
                }
            }
        }
        this.contextFactoryRegistry = map;
        this.stepFactory = stepFactory;
        this.eventPublisher = eventPublisher;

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
        IContextFactory<CMD, CTX> contextFactory =
                (IContextFactory<CMD, CTX>) contextFactoryRegistry.get(operationType);
        if (contextFactory == null) {
            throw new IllegalStateException("No context factory registered for operation: " + operationType);
        }

        List<IPipelineStep<CTX>> steps = stepFactory.<CTX>getSteps(operationType);
        if (steps.isEmpty()) {
            throw new IllegalStateException("No pipeline steps registered for operation: " + operationType);
        }

        long startedNs = System.nanoTime();
        return writeTransactionTemplate.execute(status -> {
            CTX context = contextFactory.create(command);
            try {
                for (IPipelineStep<CTX> step : steps) {
                    step.execute(context);
                }
                long elapsedMs = (System.nanoTime() - startedNs) / 1_000_000L;
                log.debug(
                        "Write pipeline [{}] committed ({} steps) for rider={} in {} ms",
                        operationType,
                        steps.size(),
                        context.callerRiderId(),
                        elapsedMs
                );
                RES result = context.getResult();
                if (eventPublisher != null) {
                    eventPublisher.publishEvent(
                            new PipelineCommittedEvent(
                                    operationType,
                                    context.callerRiderId(),
                                    command,
                                    result
                            )
                    );
                }
                return result;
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
