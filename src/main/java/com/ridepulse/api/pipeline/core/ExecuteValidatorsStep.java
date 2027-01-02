package com.ridepulse.api.pipeline.core;

import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.Set;

/**
 * Single shared pipeline step (order {@value PipelineOrder#VALIDATE}) that delegates to
 * {@link ValidatorFactory} to execute all ordered {@link IValidator} implementations for
 * the current {@link OperationType}.
 */
@Component
public class ExecuteValidatorsStep implements IPipelineStep<BasePipelineContext<?>> {

    private static final Set<OperationType> ALL_OPERATIONS = EnumSet.allOf(OperationType.class);

    private final ValidatorFactory validatorFactory;

    public ExecuteValidatorsStep(ValidatorFactory validatorFactory) {
        this.validatorFactory = validatorFactory;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return ALL_OPERATIONS;
    }

    @Override
    public int order() {
        return PipelineOrder.VALIDATE;
    }

    @Override
    public void execute(BasePipelineContext<?> context) {
        validatorFactory.validate(context);
    }
}
