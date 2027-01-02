package com.ridepulse.api.pipeline.core;

import org.springframework.stereotype.Component;

/**
 * Reusable pipeline step that executes every {@link IValidator} registered for the
 * context's {@link OperationType} in ascending {@link IValidator#order()} via {@link ValidatorFactory}.
 */
@Component
public class ValidationStep implements IPipelineStep<BasePipelineContext<?>> {

    private final ValidatorFactory validatorFactory;

    public ValidationStep(ValidatorFactory validatorFactory) {
        this.validatorFactory = validatorFactory;
    }

    @Override
    public void execute(BasePipelineContext<?> context) {
        validatorFactory.validate(context);
    }
}
