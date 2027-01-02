package com.ridepulse.api.pipeline.rider.prefs;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UpdateRiderPreferencesValidators {

    @Bean
    public IValidator<UpdateRiderPreferencesContext> riderPreferencesActiveOptionsValidator() {
        return new IValidator<>() {
            @Override public OperationType operationType() { return OperationType.UPDATE_RIDER_PREFERENCES; }
            @Override public int order() { return 10; }
            @Override
            public void validate(UpdateRiderPreferencesContext ctx) {
                if (!ctx.uniqueOptionIds().isEmpty()
                        && ctx.activeOptionCount() != ctx.uniqueOptionIds().size()) {
                    throw new IllegalArgumentException("One or more preference optionIds are invalid or inactive");
                }
            }
        };
    }
}
