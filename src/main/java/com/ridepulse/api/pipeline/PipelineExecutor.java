package com.ridepulse.api.pipeline;

import com.ridepulse.api.security.AuthResolver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Central execution engine for all RidePulse service pipelines.
 * Enforces authentication before transaction acquisition, executes database work inside
 * explicit read-only or read-write transactions, guarantees full rollback on any exception,
 * and runs post-commit response mapping only after commit succeeds.
 */
@Component
public class PipelineExecutor {

    private static final Logger log = LoggerFactory.getLogger(PipelineExecutor.class);

    private final AuthResolver authResolver;
    private final TransactionTemplate readOnlyTransactionTemplate;
    private final TransactionTemplate writeTransactionTemplate;

    public PipelineExecutor(
            AuthResolver authResolver,
            PlatformTransactionManager transactionManager
    ) {
        this.authResolver = authResolver;

        TransactionTemplate readTpl = new TransactionTemplate(transactionManager);
        readTpl.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
        readTpl.setReadOnly(true);
        this.readOnlyTransactionTemplate = readTpl;

        TransactionTemplate writeTpl = new TransactionTemplate(transactionManager);
        writeTpl.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
        writeTpl.setReadOnly(false);
        this.writeTransactionTemplate = writeTpl;
    }

    public <P, T, R> R execute(EndpointPipelineSpec<P, T, R> spec) {
        long startedNs = System.nanoTime();

        // Stage 1: Resolve caller authentication before opening any DB transaction
        Long callerRiderId = resolveCaller(spec.authMode(), spec.authHeader());
        PipelineContext<Void> initialCtx = new PipelineContext<>(
                spec.operationName(),
                spec.operationType(),
                callerRiderId,
                null
        );

        // Stage 2: Pre-transaction input validation, normalization, or external token verification
        P preparedPayload = spec.prepareStage().apply(initialCtx);
        PipelineContext<P> dbCtx = initialCtx.withPayload(preparedPayload);

        // Stage 3: Execute repository operations inside the configured transaction boundary
        T dbOutput = switch (spec.operationType()) {
            case DIAGNOSTIC -> spec.dbStage().apply(dbCtx);
            case READ_ONLY -> executeInTransaction(readOnlyTransactionTemplate, spec, dbCtx);
            case WRITE_TRANSACTIONAL -> executeInTransaction(writeTransactionTemplate, spec, dbCtx);
        };

        // Stage 4: Post-commit mapping / token issuance
        R response = spec.postProcessStage().apply(dbOutput);

        long elapsedMs = (System.nanoTime() - startedNs) / 1_000_000L;
        log.debug(
                "Pipeline [{}] ({}) completed for rider={} in {} ms",
                spec.operationName(),
                spec.operationType(),
                callerRiderId,
                elapsedMs
        );
        return response;
    }

    private Long resolveCaller(AuthMode authMode, String authHeader) {
        return switch (authMode) {
            case PUBLIC -> null;
            case OPTIONAL_RIDER -> authResolver.optionalRiderId(authHeader);
            case REQUIRED_RIDER -> authResolver.requireRiderId(authHeader);
        };
    }

    private <P, T, R> T executeInTransaction(
            TransactionTemplate template,
            EndpointPipelineSpec<P, T, R> spec,
            PipelineContext<P> dbCtx
    ) {
        return template.execute(status -> {
            try {
                return spec.dbStage().apply(dbCtx);
            } catch (RuntimeException | Error ex) {
                status.setRollbackOnly();
                log.warn(
                        "Pipeline [{}] ({}) rolling back transaction for rider={}: {}",
                        spec.operationName(),
                        spec.operationType(),
                        dbCtx.callerRiderId(),
                        ex.getMessage()
                );
                if (spec.rollbackHook() != null) {
                    try {
                        spec.rollbackHook().accept(dbCtx, ex);
                    } catch (Exception hookEx) {
                        log.error("Rollback hook failed for pipeline [{}]", spec.operationName(), hookEx);
                    }
                }
                throw ex;
            }
        });
    }
}
