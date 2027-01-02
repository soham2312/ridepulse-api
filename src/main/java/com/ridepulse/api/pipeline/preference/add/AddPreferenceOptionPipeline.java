package com.ridepulse.api.pipeline.preference.add;

import com.ridepulse.api.dto.ApiDtos.PreferenceOptionDto;
import com.ridepulse.api.pipeline.core.AuthenticateCallerStep;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.IWritePipeline;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.ValidationStep;
import com.ridepulse.api.repository.PreferenceRepository;
import com.ridepulse.api.service.PreferenceService.CreateOptionOutcome;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class AddPreferenceOptionPipeline
        implements IWritePipeline<AddPreferenceOptionCommand, AddPreferenceOptionContext, CreateOptionOutcome> {

    private final AuthenticateCallerStep authenticateCallerStep;
    private final ValidationStep validationStep;
    private final PreferenceRepository preferenceRepository;

    public AddPreferenceOptionPipeline(
            AuthenticateCallerStep authenticateCallerStep,
            ValidationStep validationStep,
            PreferenceRepository preferenceRepository
    ) {
        this.authenticateCallerStep = authenticateCallerStep;
        this.validationStep = validationStep;
        this.preferenceRepository = preferenceRepository;
    }

    @Override
    public OperationType operationType() {
        return OperationType.ADD_PREFERENCE_OPTION;
    }

    @Override
    public AddPreferenceOptionContext initContext(AddPreferenceOptionCommand command) {
        return new AddPreferenceOptionContext(command);
    }

    @Override
    public List<IPipelineStep<AddPreferenceOptionContext>> steps() {
        return List.of(
                authenticateCallerStep::execute, // 1. Authenticate caller riderId
                this::buildContext,              // 2. Build & slugify option fields
                this::fetchData,                 // 3. Fetch active category & check existing option
                validationStep::execute,         // 4. Run ordered IValidators via ValidatorFactory
                this::persistOption              // 5. Fine-grained write: public.preference_options
        );
    }

    private void buildContext(AddPreferenceOptionContext ctx) {
        String rawName = ctx.request() != null ? ctx.request().name() : null;
        ctx.setTrimmedName(rawName == null ? "" : rawName.trim());
        ctx.setSlugifiedCode(RiderValidator.slugify(rawName));
        ctx.setDescription(ctx.request() != null ? ctx.request().description() : null);
    }

    private void fetchData(AddPreferenceOptionContext ctx) {
        Optional<Long> catId = preferenceRepository.findActiveCategoryIdByCode(ctx.categoryCode());
        ctx.setCategoryId(catId);
        if (catId.isPresent() && !ctx.slugifiedCode().isEmpty()) {
            ctx.setExistingOption(
                    preferenceRepository.findOptionByCategoryIdAndCode(catId.get(), ctx.slugifiedCode())
            );
        }
    }

    private void persistOption(AddPreferenceOptionContext ctx) {
        if (ctx.existingOption().isPresent()) {
            ctx.setResult(new CreateOptionOutcome(ctx.existingOption().get(), false));
            return;
        }
        Long newId = preferenceRepository.insertUserOption(
                ctx.categoryId().orElseThrow(),
                ctx.slugifiedCode(),
                ctx.trimmedName(),
                ctx.description(),
                ctx.callerRiderId()
        );
        if (newId == null) {
            throw new IllegalStateException("Failed to generate preference option ID");
        }
        ctx.setResult(new CreateOptionOutcome(
                new PreferenceOptionDto(newId, ctx.slugifiedCode(), ctx.trimmedName(), ctx.description(), "user", 99),
                true
        ));
    }
}
