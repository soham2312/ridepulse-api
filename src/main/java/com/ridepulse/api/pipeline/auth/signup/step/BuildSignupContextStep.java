package com.ridepulse.api.pipeline.auth.signup.step;

import com.ridepulse.api.dto.ApiDtos.GoogleUserInfo;
import com.ridepulse.api.pipeline.auth.signup.CompleteSignupContext;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.security.JwtService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

@Component
public class BuildSignupContextStep implements IPipelineStep<CompleteSignupContext> {

    private final JwtService jwtService;

    public BuildSignupContextStep(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.COMPLETE_SIGNUP);
    }

    @Override
    public int order() {
        return PipelineOrder.BUILD_CONTEXT;
    }

    @Override
    public void execute(CompleteSignupContext ctx) {
        GoogleUserInfo googleUser = jwtService.verifyOnboardingToken(
                ctx.request() != null ? ctx.request().onboardingToken() : null
        );
        ctx.setGoogleUser(googleUser);
        ctx.setRawUsername(ctx.request() != null ? ctx.request().username() : null);

        String reqAvatar = ctx.request() != null ? ctx.request().avatarUrl() : null;
        ctx.setRawAvatarInput(reqAvatar != null && !reqAvatar.isBlank() ? reqAvatar : googleUser.picture());

        List<Long> opts = (ctx.request() == null || ctx.request().optionIds() == null)
                ? List.of()
                : ctx.request().optionIds().stream().distinct().toList();
        ctx.setUniqueOptionIds(opts);
    }
}
