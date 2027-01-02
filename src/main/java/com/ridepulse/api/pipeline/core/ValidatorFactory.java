package com.ridepulse.api.pipeline.core;

import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Factory that collects all {@link IValidator} implementations, indexes them by
 * {@link OperationType}, and returns them sorted in ascending {@link IValidator#order()}.
 */
@Component
public class ValidatorFactory {

    private final Map<OperationType, List<IValidator<?>>> validatorsByOperation;

    public ValidatorFactory(List<IValidator<?>> validators) {
        Map<OperationType, List<IValidator<?>>> grouped = new EnumMap<>(OperationType.class);
        if (validators != null) {
            validators.stream()
                    .sorted(Comparator.comparingInt(IValidator::order))
                    .collect(Collectors.groupingBy(
                            IValidator::operationType,
                            () -> new EnumMap<>(OperationType.class),
                            Collectors.toList()
                    ))
                    .forEach((op, list) -> grouped.put(op, List.copyOf(list)));
        }
        this.validatorsByOperation = grouped;
    }

    @SuppressWarnings("unchecked")
    public <C extends BasePipelineContext<?>> List<IValidator<C>> getValidators(OperationType operationType) {
        List<IValidator<?>> raw = validatorsByOperation.getOrDefault(operationType, List.of());
        return (List<IValidator<C>>) (List<?>) raw;
    }

    public <C extends BasePipelineContext<?>> void validate(C context) {
        for (IValidator<C> validator : this.<C>getValidators(context.operationType())) {
            validator.validate(context);
        }
    }
}
