package com.ridepulse.api.pipeline.rider.prefs.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.rider.prefs.UpdateRiderPreferencesContext;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

@Component
public class BuildUpdateRiderPreferencesContextStep implements IPipelineStep<UpdateRiderPreferencesContext> {

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.UPDATE_RIDER_PREFERENCES);
    }

    @Override
    public int order() {
        return PipelineOrder.BUILD_CONTEXT;
    }

    @Override
    public void execute(UpdateRiderPreferencesContext ctx) {
        List<Long> optionIds = (ctx.request() == null || ctx.request().optionIds() == null)
                ? List.of()
                : ctx.request().optionIds().stream().distinct().toList();
        ctx.setUniqueOptionIds(optionIds);
    }
}
