package com.ridepulse.api.pipeline;

/**
 * Immutable execution context threaded through every stage of an endpoint pipeline.
 *
 * @param operationName logical endpoint identifier (e.g. {@code "rides.create"})
 * @param operationType transaction and rollback semantics
 * @param callerRiderId authenticated rider ID, or {@code null} for guest/public calls
 * @param payload       prepared/validated payload passed into the database stage
 */
public record PipelineContext<P>(
        String operationName,
        OperationType operationType,
        Long callerRiderId,
        P payload
) {
    public <N> PipelineContext<N> withPayload(N nextPayload) {
        return new PipelineContext<>(operationName, operationType, callerRiderId, nextPayload);
    }
}
