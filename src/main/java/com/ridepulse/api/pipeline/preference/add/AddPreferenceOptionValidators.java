package com.ridepulse.api.pipeline.preference.add;

import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.NoSuchElementException;

@Configuration
public class AddPreferenceOptionValidators {

    @Bean
    public IValidator<AddPreferenceOptionContext> addOptionNameValidator() {
        return new IValidator<>() {
            @Override public OperationType operationType() { return OperationType.ADD_PREFERENCE_OPTION; }
            @Override public int order() { return 10; }
            @Override
            public void validate(AddPreferenceOptionContext ctx) {
                if (ctx.trimmedName().isEmpty()) {
                    throw new IllegalArgumentException("Option name is required");
                }
                if (ctx.slugifiedCode().isEmpty()) {
                    throw new IllegalArgumentException("Option name must contain letters or numbers");
                }
            }
        };
    }

    @Bean
    public IValidator<AddPreferenceOptionContext> addOptionCategoryValidator() {
        return new IValidator<>() {
            @Override public OperationType operationType() { return OperationType.ADD_PREFERENCE_OPTION; }
            @Override public int order() { return 20; }
            @Override
            public void validate(AddPreferenceOptionContext ctx) {
                if (ctx.categoryId().isEmpty()) {
                    throw new NoSuchElementException("Preference category not found: " + ctx.categoryCode());
                }
            }
        };
    }
}
