package com.ridepulse.api.pipeline.preference.add.step;

import com.ridepulse.api.dto.ApiDtos.PreferenceOptionDto;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.preference.add.AddPreferenceOptionContext;
import com.ridepulse.api.repository.PreferenceRepository;
import com.ridepulse.api.service.PreferenceService.CreateOptionOutcome;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class WritePreferenceOptionStep implements IPipelineStep<AddPreferenceOptionContext> {

    private final PreferenceRepository preferenceRepository;

    public WritePreferenceOptionStep(PreferenceRepository preferenceRepository) {
        this.preferenceRepository = preferenceRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.ADD_PREFERENCE_OPTION);
    }

    @Override
    public int order() {
        return PipelineOrder.WRITE_PRIMARY;
    }

    @Override
    public void execute(AddPreferenceOptionContext ctx) {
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
