package com.ridepulse.api.pipeline.ride.complete.step;

import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.complete.CompleteRideContext;
import com.ridepulse.api.repository.NotificationRepository;
import com.ridepulse.api.repository.RideRepository;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class WriteCompleteRideStep implements IPipelineStep<CompleteRideContext> {

    private final RideRepository rideRepository;
    private final NotificationRepository notificationRepository;

    public WriteCompleteRideStep(
            RideRepository rideRepository,
            NotificationRepository notificationRepository
    ) {
        this.rideRepository = rideRepository;
        this.notificationRepository = notificationRepository;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.COMPLETE_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.WRITE_PRIMARY;
    }

    @Override
    public void execute(CompleteRideContext ctx) {
        rideRepository.markRideCompleted(ctx.rideId(), ctx.actualDistanceKm());
        notificationRepository.clearPendingAgreementsForCompletedRide(ctx.rideId());
    }
}
