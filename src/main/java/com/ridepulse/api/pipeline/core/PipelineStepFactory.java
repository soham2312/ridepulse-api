package com.ridepulse.api.pipeline.core;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Factory that collects all {@link IPipelineStep} components, groups them by
 * {@link OperationType}, and returns them sorted in ascending {@link IPipelineStep#order()}.
 */
@Component
public class PipelineStepFactory {

    private final Map<OperationType, List<IPipelineStep<?>>> stepsByOperation;

    public PipelineStepFactory(List<IPipelineStep<?>> steps) {
        Map<OperationType, List<IPipelineStep<?>>> grouped = new EnumMap<>(OperationType.class);
        if (steps != null) {
            for (IPipelineStep<?> step : steps) {
                for (OperationType op : step.supportedOperations()) {
                    grouped.computeIfAbsent(op, k -> new ArrayList<>()).add(step);
                }
            }
            grouped.replaceAll((op, list) -> list.stream()
                    .sorted(Comparator.comparingInt(IPipelineStep::order))
                    .toList());
        }
        this.stepsByOperation = grouped;
    }

    @SuppressWarnings("unchecked")
    public <C extends BasePipelineContext<?>> List<IPipelineStep<C>> getSteps(OperationType operationType) {
        List<IPipelineStep<?>> raw = stepsByOperation.getOrDefault(operationType, List.of());
        return (List<IPipelineStep<C>>) (List<?>) raw;
    }
}
