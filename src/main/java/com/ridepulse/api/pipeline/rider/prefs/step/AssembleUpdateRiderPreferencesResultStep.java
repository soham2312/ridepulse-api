package com.ridepulse.api.pipeline.rider.prefs.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.rider.prefs.UpdateRiderPreferencesContext;
import com.ridepulse.api.repository.RiderRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class AssembleUpdateRiderPreferencesResultStep implements IPipelineStep<UpdateRiderPreferencesContext> {

    private final RiderRepository riderRepository;

    public AssembleUpdateRiderPreferencesResultStep(RiderRepository riderRepository) {
        this.riderRepository = riderRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.UPDATE_RIDER_PREFERENCES);
    }

    @Override
    public int order() {
        return PipelineOrder.ASSEMBLE_RESULT;
    }

    @Override
    public void execute(UpdateRiderPreferencesContext ctx) {
        ctx.setResult(riderRepository.findRiderPreferences(ctx.callerRiderId()));
    }
}
