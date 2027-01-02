package com.ridepulse.api.pipeline.rider.profile;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.NoSuchElementException;

@Configuration
public class UpdateRiderProfileValidators {

    @Bean
    public IValidator<UpdateRiderProfileContext> profileRiderExistsValidator() {
        return new IValidator<>() {
            @Override public OperationType operationType() { return OperationType.UPDATE_RIDER_PROFILE; }
            @Override public int order() { return 10; }
            @Override
            public void validate(UpdateRiderProfileContext ctx) {
                if (ctx.currentRider().isEmpty()) {
                    throw new NoSuchElementException("Rider not found");
                }
            }
        };
    }

    @Bean
    public IValidator<UpdateRiderProfileContext> profileUsernameFormatValidator() {
        return new IValidator<>() {
            @Override public OperationType operationType() { return OperationType.UPDATE_RIDER_PROFILE; }
            @Override public int order() { return 20; }
            @Override
            public void validate(UpdateRiderProfileContext ctx) {
                if (ctx.isUsernameUpdateRequested()) {
                    RiderValidator.validateAndNormalizeUsername(ctx.requestedUsername());
                }
            }
        };
    }

    @Bean
    public IValidator<UpdateRiderProfileContext> profileAvatarValidator() {
        return new IValidator<>() {
            @Override public OperationType operationType() { return OperationType.UPDATE_RIDER_PROFILE; }
            @Override public int order() { return 30; }
            @Override
            public void validate(UpdateRiderProfileContext ctx) {
                if (ctx.isAvatarUpdateRequested()) {
                    RiderValidator.validateAvatarUrl(ctx.rawAvatarInput());
                }
            }
        };
    }

    @Bean
    public IValidator<UpdateRiderProfileContext> profileUsernameUniqueValidator() {
        return new IValidator<>() {
            @Override public OperationType operationType() { return OperationType.UPDATE_RIDER_PROFILE; }
            @Override public int order() { return 40; }
            @Override
            public void validate(UpdateRiderProfileContext ctx) {
                if (ctx.isUsernameTaken()) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken");
                }
            }
        };
    }
}
