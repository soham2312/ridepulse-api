package com.ridepulse.api.pipeline.auth.signup.step;

import com.ridepulse.api.dto.ApiDtos.AuthSessionResponse;
import com.ridepulse.api.dto.ApiDtos.RiderPreferenceDto;
import com.ridepulse.api.dto.ApiDtos.RiderProfileResponse;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.auth.signup.CompleteSignupContext;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.repository.RiderRepository;
import com.ridepulse.api.security.JwtService;
import com.ridepulse.api.service.RiderService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;

@Component
public class AssembleSignupSessionStep implements IPipelineStep<CompleteSignupContext> {

    private final RiderRepository riderRepository;
    private final JwtService jwtService;

    public AssembleSignupSessionStep(RiderRepository riderRepository, JwtService jwtService) {
        this.riderRepository = riderRepository;
        this.jwtService = jwtService;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.COMPLETE_SIGNUP);
    }

    @Override
    public int order() {
        return PipelineOrder.ASSEMBLE_RESULT;
    }

    @Override
    public void execute(CompleteSignupContext ctx) {
        Long riderId = ctx.persistedRiderId();
        RiderSummaryDto saved = riderRepository.findById(riderId)
                .orElseThrow(() -> new NoSuchElementException("Rider not found"));
        List<RiderPreferenceDto> prefs = riderRepository.findRiderPreferences(riderId);
        RiderProfileResponse profile = RiderService.toProfileResponse(saved, prefs);
        String accessToken = jwtService.createToken(profile.id(), profile.username());
        ctx.setResult(new AuthSessionResponse(accessToken, profile));
    }
}
