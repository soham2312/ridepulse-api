package com.ridepulse.api.pipeline.preference;

import com.ridepulse.api.dto.ApiDtos.PreferenceOptionDto;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineStageOrder;
import com.ridepulse.api.repository.PreferenceRepository;
import com.ridepulse.api.service.PreferenceService.CreateOptionOutcome;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.NoSuchElementException;
import java.util.Optional;

@Configuration
public class AddPreferenceOptionPipelineConfig {

    @Bean
    public IPipelineStep<AddPreferenceOptionContext> addOptionBuildContextStep() {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.ADD_PREFERENCE_OPTION; }
            @Override public int order() { return PipelineStageOrder.BUILD_CONTEXT; }
            @Override
            public void execute(AddPreferenceOptionContext ctx) {
                String rawName = ctx.request() != null ? ctx.request().name() : null;
                ctx.setTrimmedName(rawName == null ? "" : rawName.trim());
                ctx.setSlugifiedCode(RiderValidator.slugify(rawName));
                ctx.setDescription(ctx.request() != null ? ctx.request().description() : null);
            }
        };
    }

    @Bean
    public IPipelineStep<AddPreferenceOptionContext> addOptionFetchDataStep(
            PreferenceRepository preferenceRepository
    ) {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.ADD_PREFERENCE_OPTION; }
            @Override public int order() { return PipelineStageOrder.FETCH_DATA; }
            @Override
            public void execute(AddPreferenceOptionContext ctx) {
                Optional<Long> catId = preferenceRepository.findActiveCategoryIdByCode(ctx.categoryCode());
                ctx.setCategoryId(catId);
                if (catId.isPresent() && !ctx.slugifiedCode().isEmpty()) {
                    ctx.setExistingOption(
                            preferenceRepository.findOptionByCategoryIdAndCode(catId.get(), ctx.slugifiedCode())
                    );
                }
            }
        };
    }

    @Bean
    public IValidator<AddPreferenceOptionContext> addOptionNameRequiredValidator() {
        return new IValidator<>() {
            @Override public OperationType supportedOperation() { return OperationType.ADD_PREFERENCE_OPTION; }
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
    public IValidator<AddPreferenceOptionContext> addOptionCategoryExistsValidator() {
        return new IValidator<>() {
            @Override public OperationType supportedOperation() { return OperationType.ADD_PREFERENCE_OPTION; }
            @Override public int order() { return 20; }
            @Override
            public void validate(AddPreferenceOptionContext ctx) {
                if (ctx.categoryId().isEmpty()) {
                    throw new NoSuchElementException(
                            "Preference category not found: " + ctx.categoryCode()
                    );
                }
            }
        };
    }

    @Bean
    public IPipelineStep<AddPreferenceOptionContext> addOptionProcessStep() {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.ADD_PREFERENCE_OPTION; }
            @Override public int order() { return PipelineStageOrder.PROCESS_AND_CALCULATE; }
            @Override
            public void execute(AddPreferenceOptionContext ctx) {
                // Slug & category binding verified
            }
        };
    }

    @Bean
    public IPipelineStep<AddPreferenceOptionContext> addOptionPersistStep(
            PreferenceRepository preferenceRepository
    ) {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.ADD_PREFERENCE_OPTION; }
            @Override public int order() { return PipelineStageOrder.PERSIST_WRITES; }
            @Override
            public void execute(AddPreferenceOptionContext ctx) {
                if (ctx.existingOption().isPresent()) {
                    ctx.setResult(new CreateOptionOutcome(ctx.existingOption().get(), false));
                    return;
                }
                Long categoryId = ctx.categoryId().orElseThrow();
                Long newId = preferenceRepository.insertUserOption(
                        categoryId,
                        ctx.slugifiedCode(),
                        ctx.trimmedName(),
                        ctx.description(),
                        ctx.callerRiderId()
                );
                if (newId == null) {
                    throw new IllegalStateException("Failed to generate preference option ID");
                }
                ctx.setResult(new CreateOptionOutcome(
                        new PreferenceOptionDto(
                                newId,
                                ctx.slugifiedCode(),
                                ctx.trimmedName(),
                                ctx.description(),
                                "user",
                                99
                        ),
                        true
                ));
            }
        };
    }
}
