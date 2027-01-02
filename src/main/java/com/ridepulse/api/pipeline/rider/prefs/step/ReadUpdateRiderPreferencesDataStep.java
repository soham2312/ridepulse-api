package com.ridepulse.api.pipeline.rider.prefs.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.rider.prefs.UpdateRiderPreferencesContext;
import com.ridepulse.api.repository.PreferenceRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class ReadUpdateRiderPreferencesDataStep implements IPipelineStep<UpdateRiderPreferencesContext> {

    private final PreferenceRepository preferenceRepository;

    public ReadUpdateRiderPreferencesDataStep(PreferenceRepository preferenceRepository) {
        this.preferenceRepository = preferenceRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.UPDATE_RIDER_PREFERENCES);
    }

    @Override
    public int order() {
        return PipelineOrder.READ_DATA;
    }

    @Override
    public void execute(UpdateRiderPreferencesContext ctx) {
        if (!ctx.uniqueOptionIds().isEmpty()) {
            ctx.setActiveOptionCount(preferenceRepository.countActiveOptionsByIds(ctx.uniqueOptionIds()));
        }
    }
}
