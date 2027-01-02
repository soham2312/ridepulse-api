package com.ridepulse.api.pipeline.preference.add.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.preference.add.AddPreferenceOptionContext;
import com.ridepulse.api.repository.PreferenceRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;

@Component
public class ReadAddPreferenceOptionDataStep implements IPipelineStep<AddPreferenceOptionContext> {

    private final PreferenceRepository preferenceRepository;

    public ReadAddPreferenceOptionDataStep(PreferenceRepository preferenceRepository) {
        this.preferenceRepository = preferenceRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.ADD_PREFERENCE_OPTION);
    }

    @Override
    public int order() {
        return PipelineOrder.READ_DATA;
    }

    @Override
    public void execute(AddPreferenceOptionContext ctx) {
        Optional<Long> catId = preferenceRepository.findActiveCategoryIdByCode(ctx.categoryCode());
        ctx.setCategoryId(catId);
        if (catId.isPresent() && !ctx.slugifiedCode().isEmpty()) {
            ctx.setExistingOption(
                    preferenceRepository.findOptionByCategoryIdAndCode(catId.get(), ctx.slugifiedCode())
            );
        }
    }
}
