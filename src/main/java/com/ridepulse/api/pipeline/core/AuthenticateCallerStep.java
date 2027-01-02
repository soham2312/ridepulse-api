package com.ridepulse.api.pipeline.core;

import com.ridepulse.api.security.AuthResolver;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.Set;

/**
 * Shared pipeline step (order {@value PipelineOrder#AUTHENTICATE}) that resolves and enforces
 * a valid Bearer JWT rider ID on all authenticated write operations.
 */
@Component
public class AuthenticateCallerStep implements IPipelineStep<BasePipelineContext<?>> {

    private static final Set<OperationType> AUTHENTICATED_OPERATIONS = EnumSet.complementOf(
            EnumSet.of(OperationType.COMPLETE_SIGNUP)
    );

    private final AuthResolver authResolver;

    public AuthenticateCallerStep(AuthResolver authResolver) {
        this.authResolver = authResolver;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return AUTHENTICATED_OPERATIONS;
    }

    @Override
    public int order() {
        return PipelineOrder.AUTHENTICATE;
    }

    @Override
    public void execute(BasePipelineContext<?> context) {
        Long riderId = authResolver.requireRiderId(context.authHeader());
        context.setCallerRiderId(riderId);
    }
}
