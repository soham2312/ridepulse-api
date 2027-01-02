package com.ridepulse.api.pipeline.core;

import com.ridepulse.api.security.AuthResolver;
import org.springframework.stereotype.Component;

/**
 * Reusable pipeline step that resolves and enforces a valid Bearer JWT rider ID
 * on any authenticated write {@link BasePipelineContext}.
 */
@Component
public class AuthenticateCallerStep implements IPipelineStep<BasePipelineContext<?>> {

    private final AuthResolver authResolver;

    public AuthenticateCallerStep(AuthResolver authResolver) {
        this.authResolver = authResolver;
    }

    @Override
    public void execute(BasePipelineContext<?> context) {
        Long riderId = authResolver.requireRiderId(context.authHeader());
        context.setCallerRiderId(riderId);
    }
}
