package com.ridepulse.api.pipeline.auth.signup.step;

import com.ridepulse.api.pipeline.auth.signup.CompleteSignupContext;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.repository.RiderRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class WriteSignupPreferencesStep implements IPipelineStep<CompleteSignupContext> {

    private final RiderRepository riderRepository;

    public WriteSignupPreferencesStep(RiderRepository riderRepository) {
        this.riderRepository = riderRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.COMPLETE_SIGNUP);
    }

    @Override
    public int order() {
        return PipelineOrder.WRITE_SECONDARY;
    }

    @Override
    public void execute(CompleteSignupContext ctx) {
        riderRepository.deleteRiderPreferences(ctx.persistedRiderId());
        riderRepository.insertRiderPreferencesBatch(ctx.persistedRiderId(), ctx.uniqueOptionIds());
    }
}
