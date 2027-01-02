package com.ridepulse.api.pipeline.auth.signup.step;

import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.auth.signup.CompleteSignupContext;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.repository.PreferenceRepository;
import com.ridepulse.api.repository.RiderRepository;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;

@Component
public class ReadSignupDataStep implements IPipelineStep<CompleteSignupContext> {

    private final RiderRepository riderRepository;
    private final PreferenceRepository preferenceRepository;

    public ReadSignupDataStep(
            RiderRepository riderRepository,
            PreferenceRepository preferenceRepository
    ) {
        this.riderRepository = riderRepository;
        this.preferenceRepository = preferenceRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.COMPLETE_SIGNUP);
    }

    @Override
    public int order() {
        return PipelineOrder.READ_DATA;
    }

    @Override
    public void execute(CompleteSignupContext ctx) {
        Optional<RiderSummaryDto> existing = riderRepository.findByGoogleSub(ctx.googleUser().sub());
        ctx.setExistingRider(existing);

        if (RiderValidator.isValidUsername(ctx.rawUsername())) {
            String candidate = ctx.rawUsername().trim();
            boolean taken = existing.isPresent()
                    ? riderRepository.existsByUsernameIgnoreCaseAndIdNot(candidate, existing.get().id())
                    : riderRepository.existsByUsernameIgnoreCase(candidate);
            ctx.setUsernameTaken(taken);
        }

        if (!ctx.uniqueOptionIds().isEmpty()) {
            ctx.setActiveOptionCount(preferenceRepository.countActiveOptionsByIds(ctx.uniqueOptionIds()));
        }
    }
}
