package com.ridepulse.api.pipeline.ride.create.step;

import com.ridepulse.api.dto.ApiDtos.CreateRideRequest;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.create.CreateRideContext;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

@Component
public class BuildCreateRideContextStep implements IPipelineStep<CreateRideContext> {

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.CREATE_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.BUILD_CONTEXT;
    }

    @Override
    public void execute(CreateRideContext ctx) {
        CreateRideRequest req = ctx.request();
        ctx.setTrimmedTitle(req != null && req.title() != null ? req.title().trim() : "");
        ctx.setTrimmedRouteSummary(req != null && req.routeSummary() != null ? req.routeSummary().trim() : "");
        ctx.setTrimmedDescription(req != null ? RiderValidator.trimToNull(req.description()) : null);
        ctx.setRawStartTime(req != null && req.startTime() != null ? req.startTime().trim() : "");
        ctx.setTrimmedHostPhone(req != null ? RiderValidator.trimToNull(req.hostPhone()) : null);
        List<Long> opts = (req == null || req.optionIds() == null)
                ? List.of()
                : req.optionIds().stream().distinct().toList();
        ctx.setUniqueOptionIds(opts);
    }
}
