package com.ridepulse.api.pipeline.ride.update.step;

import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.dto.ApiDtos.RideDetailResponse;
import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.update.UpdateRideContext;
import com.ridepulse.api.repository.NotificationRepository;
import com.ridepulse.api.repository.RideRepository;
import com.ridepulse.api.service.NotificationSseHub;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;

@Component
public class AssembleUpdateRideResultStep implements IPipelineStep<UpdateRideContext> {

    private final RideRepository rideRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationSseHub notificationSseHub;

    public AssembleUpdateRideResultStep(
            RideRepository rideRepository,
            NotificationRepository notificationRepository,
            NotificationSseHub notificationSseHub
    ) {
        this.rideRepository = rideRepository;
        this.notificationRepository = notificationRepository;
        this.notificationSseHub = notificationSseHub;
    }

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.UPDATE_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.ASSEMBLE_RESULT;
    }

    @Override
    public void execute(UpdateRideContext ctx) {
        List<NotificationDto> fannedOut = ctx.fannedOutNotifications();
        if (!fannedOut.isEmpty()) {
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(
                        new TransactionSynchronization() {
                            @Override
                            public void afterCommit() {
                                notificationSseHub.pushNotifications(fannedOut);
                            }
                        }
                );
            } else {
                notificationSseHub.pushNotifications(fannedOut);
            }
        }

        RideSummaryDto summary = rideRepository.findRideSummaryById(ctx.rideId(), ctx.callerRiderId())
                .orElseThrow(() -> new NoSuchElementException("Ride not found"));
        ctx.setResult(new RideDetailResponse(
                summary,
                rideRepository.findRideParticipants(ctx.rideId()),
                rideRepository.findRideStops(ctx.rideId()),
                rideRepository.findVisibleHostPhone(ctx.rideId(), ctx.callerRiderId()),
                notificationRepository
                        .findLatestChangeSummaryForRide(ctx.rideId(), ctx.callerRiderId(), summary.creatorId())
                        .orElse(null)
        ));
    }
}
