package com.ridepulse.api.pipeline;

import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Declarative 4-stage pipeline specification for a backend endpoint:
 * <ol>
 *   <li><b>Auth Stage</b> ({@link AuthMode}) — resolves caller identity before opening a DB transaction.</li>
 *   <li><b>Prepare / Validate Stage</b> — normalizes inputs or performs external OAuth/JWT verification outside the DB transaction.</li>
 *   <li><b>Transactional DB Stage</b> — runs pure repository operations inside a managed {@link OperationType} transaction with automatic rollback.</li>
 *   <li><b>Post-Process Stage</b> — maps or signs outputs (such as JWT tokens) only after DB commit succeeds.</li>
 * </ol>
 */
public final class EndpointPipelineSpec<P, T, R> {

    private final String operationName;
    private final OperationType operationType;
    private final AuthMode authMode;
    private final String authHeader;
    private final Function<PipelineContext<Void>, P> prepareStage;
    private final Function<PipelineContext<P>, T> dbStage;
    private final BiConsumer<PipelineContext<P>, Throwable> rollbackHook;
    private final Function<T, R> postProcessStage;

    private EndpointPipelineSpec(
            String operationName,
            OperationType operationType,
            AuthMode authMode,
            String authHeader,
            Function<PipelineContext<Void>, P> prepareStage,
            Function<PipelineContext<P>, T> dbStage,
            BiConsumer<PipelineContext<P>, Throwable> rollbackHook,
            Function<T, R> postProcessStage
    ) {
        this.operationName = Objects.requireNonNull(operationName, "operationName");
        this.operationType = Objects.requireNonNull(operationType, "operationType");
        this.authMode = Objects.requireNonNull(authMode, "authMode");
        this.authHeader = authHeader;
        this.prepareStage = Objects.requireNonNull(prepareStage, "prepareStage");
        this.dbStage = Objects.requireNonNull(dbStage, "dbStage");
        this.rollbackHook = rollbackHook;
        this.postProcessStage = Objects.requireNonNull(postProcessStage, "postProcessStage");
    }

    public static AuthStageBuilder of(String operationName, OperationType operationType) {
        return new AuthStageBuilder(operationName, operationType);
    }

    public String operationName() {
        return operationName;
    }

    public OperationType operationType() {
        return operationType;
    }

    public AuthMode authMode() {
        return authMode;
    }

    public String authHeader() {
        return authHeader;
    }

    public Function<PipelineContext<Void>, P> prepareStage() {
        return prepareStage;
    }

    public Function<PipelineContext<P>, T> dbStage() {
        return dbStage;
    }

    public BiConsumer<PipelineContext<P>, Throwable> rollbackHook() {
        return rollbackHook;
    }

    public Function<T, R> postProcessStage() {
        return postProcessStage;
    }

    public static final class AuthStageBuilder {
        private final String operationName;
        private final OperationType operationType;

        private AuthStageBuilder(String operationName, OperationType operationType) {
            this.operationName = operationName;
            this.operationType = operationType;
        }

        public PrepareStageBuilder<Void> publicAccess() {
            return new PrepareStageBuilder<>(operationName, operationType, AuthMode.PUBLIC, null, ctx -> null);
        }

        public PrepareStageBuilder<Void> optionalAuth(String authHeader) {
            return new PrepareStageBuilder<>(operationName, operationType, AuthMode.OPTIONAL_RIDER, authHeader, ctx -> null);
        }

        public PrepareStageBuilder<Void> requireAuth(String authHeader) {
            return new PrepareStageBuilder<>(operationName, operationType, AuthMode.REQUIRED_RIDER, authHeader, ctx -> null);
        }
    }

    public static final class PrepareStageBuilder<P> {
        private final String operationName;
        private final OperationType operationType;
        private final AuthMode authMode;
        private final String authHeader;
        private final Function<PipelineContext<Void>, P> prepareStage;

        private PrepareStageBuilder(
                String operationName,
                OperationType operationType,
                AuthMode authMode,
                String authHeader,
                Function<PipelineContext<Void>, P> prepareStage
        ) {
            this.operationName = operationName;
            this.operationType = operationType;
            this.authMode = authMode;
            this.authHeader = authHeader;
            this.prepareStage = prepareStage;
        }

        public <N> PrepareStageBuilder<N> prepare(Function<PipelineContext<Void>, N> nextPrepare) {
            return new PrepareStageBuilder<>(operationName, operationType, authMode, authHeader, nextPrepare);
        }

        public <T> DbStageBuilder<P, T> executeDb(Function<PipelineContext<P>, T> dbStage) {
            return new DbStageBuilder<>(operationName, operationType, authMode, authHeader, prepareStage, dbStage);
        }
    }

    public static final class DbStageBuilder<P, T> {
        private final String operationName;
        private final OperationType operationType;
        private final AuthMode authMode;
        private final String authHeader;
        private final Function<PipelineContext<Void>, P> prepareStage;
        private final Function<PipelineContext<P>, T> dbStage;
        private BiConsumer<PipelineContext<P>, Throwable> rollbackHook;

        private DbStageBuilder(
                String operationName,
                OperationType operationType,
                AuthMode authMode,
                String authHeader,
                Function<PipelineContext<Void>, P> prepareStage,
                Function<PipelineContext<P>, T> dbStage
        ) {
            this.operationName = operationName;
            this.operationType = operationType;
            this.authMode = authMode;
            this.authHeader = authHeader;
            this.prepareStage = prepareStage;
            this.dbStage = dbStage;
        }

        public DbStageBuilder<P, T> onRollback(BiConsumer<PipelineContext<P>, Throwable> hook) {
            this.rollbackHook = hook;
            return this;
        }

        public <R> EndpointPipelineSpec<P, T, R> mapResponse(Function<T, R> postProcess) {
            return new EndpointPipelineSpec<>(
                    operationName,
                    operationType,
                    authMode,
                    authHeader,
                    prepareStage,
                    dbStage,
                    rollbackHook,
                    postProcess
            );
        }

        public EndpointPipelineSpec<P, T, T> build() {
            return mapResponse(Function.identity());
        }
    }
}
