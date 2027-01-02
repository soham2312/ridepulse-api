package com.ridepulse.api.pipeline.auth.signup;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Configuration
public class CompleteSignupValidators {

    @Bean
    public IValidator<CompleteSignupContext> signupUsernameFormatValidator() {
        return new IValidator<>() {
            @Override public OperationType operationType() { return OperationType.COMPLETE_SIGNUP; }
            @Override public int order() { return 10; }
            @Override
            public void validate(CompleteSignupContext ctx) {
                RiderValidator.validateAndNormalizeUsername(ctx.rawUsername());
            }
        };
    }

    @Bean
    public IValidator<CompleteSignupContext> signupAvatarValidator() {
        return new IValidator<>() {
            @Override public OperationType operationType() { return OperationType.COMPLETE_SIGNUP; }
            @Override public int order() { return 20; }
            @Override
            public void validate(CompleteSignupContext ctx) {
                RiderValidator.validateAvatarUrl(ctx.rawAvatarInput());
            }
        };
    }

    @Bean
    public IValidator<CompleteSignupContext> signupPreferencesValidator() {
        return new IValidator<>() {
            @Override public OperationType operationType() { return OperationType.COMPLETE_SIGNUP; }
            @Override public int order() { return 30; }
            @Override
            public void validate(CompleteSignupContext ctx) {
                if (ctx.uniqueOptionIds().isEmpty()) {
                    throw new IllegalArgumentException("Please select at least one riding preference");
                }
                if (ctx.activeOptionCount() != ctx.uniqueOptionIds().size()) {
                    throw new IllegalArgumentException("One or more preference optionIds are invalid or inactive");
                }
            }
        };
    }

    @Bean
    public IValidator<CompleteSignupContext> signupUsernameUniqueValidator() {
        return new IValidator<>() {
            @Override public OperationType operationType() { return OperationType.COMPLETE_SIGNUP; }
            @Override public int order() { return 40; }
            @Override
            public void validate(CompleteSignupContext ctx) {
                if (ctx.isUsernameTaken()) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken");
                }
            }
        };
    }
}
