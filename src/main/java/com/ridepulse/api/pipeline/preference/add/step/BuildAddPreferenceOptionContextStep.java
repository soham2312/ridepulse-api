package com.ridepulse.api.pipeline.preference.add.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.preference.add.AddPreferenceOptionContext;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class BuildAddPreferenceOptionContextStep implements IPipelineStep<AddPreferenceOptionContext> {

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.ADD_PREFERENCE_OPTION);
    }

    @Override
    public int order() {
        return PipelineOrder.BUILD_CONTEXT;
    }

    @Override
    public void execute(AddPreferenceOptionContext ctx) {
        String rawName = ctx.request() != null ? ctx.request().name() : null;
        ctx.setTrimmedName(rawName == null ? "" : rawName.trim());
        ctx.setSlugifiedCode(RiderValidator.slugify(rawName));
        ctx.setDescription(ctx.request() != null ? ctx.request().description() : null);
    }
}
