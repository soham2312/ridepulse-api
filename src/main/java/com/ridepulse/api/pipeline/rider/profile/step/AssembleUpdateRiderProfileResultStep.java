package com.ridepulse.api.pipeline.rider.profile.step;

import com.ridepulse.api.dto.ApiDtos.RiderPreferenceDto;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.rider.profile.UpdateRiderProfileContext;
import com.ridepulse.api.repository.RiderRepository;
import com.ridepulse.api.service.RiderService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;

@Component
public class AssembleUpdateRiderProfileResultStep implements IPipelineStep<UpdateRiderProfileContext> {

    private final RiderRepository riderRepository;

    public AssembleUpdateRiderProfileResultStep(RiderRepository riderRepository) {
        this.riderRepository = riderRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.UPDATE_RIDER_PROFILE);
    }

    @Override
    public int order() {
        return PipelineOrder.ASSEMBLE_RESULT;
    }

    @Override
    public void execute(UpdateRiderProfileContext ctx) {
        RiderSummaryDto updated = riderRepository.findById(ctx.callerRiderId())
                .orElseThrow(() -> new NoSuchElementException("Rider not found"));
        List<RiderPreferenceDto> prefs = riderRepository.findRiderPreferences(ctx.callerRiderId());
        ctx.setResult(RiderService.toProfileResponse(updated, prefs));
    }
}
