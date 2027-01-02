package com.ridepulse.api.pipeline.notification.respond.step;

import com.ridepulse.api.dto.ApiDtos.RespondNotificationRequest;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.notification.respond.RespondTripChangeContext;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Set;

@Component
public class BuildRespondTripChangeContextStep implements IPipelineStep<RespondTripChangeContext> {

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.RESPOND_TRIP_CHANGE);
    }

    @Override
    public int order() {
        return PipelineOrder.BUILD_CONTEXT;
    }

    @Override
    public void execute(RespondTripChangeContext ctx) {
        RespondNotificationRequest req = ctx.request();
        String action = (req != null && req.action() != null)
                ? req.action().trim().toUpperCase(Locale.ROOT)
                : "";
        ctx.setNormalizedAction(action);
        ctx.setTrimmedCallbackPhone(req != null ? RiderValidator.trimToNull(req.callbackPhone()) : null);
        ctx.setTrimmedCallbackNote(req != null ? RiderValidator.trimToNull(req.callbackNote()) : null);
    }
}
