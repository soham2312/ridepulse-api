package com.ridepulse.api.event;

import com.ridepulse.api.dto.ApiDtos.DomainEventDto;
import com.ridepulse.api.dto.ApiDtos.FriendshipStatusResponse;
import com.ridepulse.api.dto.ApiDtos.NotificationDto;
import com.ridepulse.api.dto.ApiDtos.RideDetailResponse;
import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.dto.ApiDtos.RiderProfileResponse;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.repository.RideRepository;
import com.ridepulse.api.service.DomainEventSseHub;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Publishes typed domain events to {@link DomainEventSseHub} strictly {@code AFTER_COMMIT}
 * so connected web/mobile clients receive authoritative real-time state updates and never
 * observe uncommitted or rolled-back writes.
 */
@Component
public class DomainEventTransactionListener {

    private final DomainEventSseHub domainEventSseHub;
    private final RideRepository rideRepository;

    public DomainEventTransactionListener(
            DomainEventSseHub domainEventSseHub,
            RideRepository rideRepository
    ) {
        this.domainEventSseHub = domainEventSseHub;
        this.rideRepository = rideRepository;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onPipelineCommitted(PipelineCommittedEvent committed) {
        Long actorId = committed.actorRiderId();
        Object result = committed.result();

        switch (committed.operationType()) {
            case CREATE_RIDE -> {
                if (result instanceof RideDetailResponse detail) {
                    broadcastRideEvent("ride.created", detail.ride(), actorId);
                }
            }
            case UPDATE_RIDE -> {
                if (result instanceof RideDetailResponse detail) {
                    if ("cancelled".equals(detail.ride().status())) {
                        domainEventSseHub.broadcastGlobal(newEvent(
                                "ride.deleted",
                                detail.ride().id(),
                                actorId,
                                null,
                                null,
                                null
                        ));
                    } else {
                        broadcastRideEvent("ride.upserted", detail.ride(), actorId);
                    }
                }
            }
            case JOIN_RIDE -> {
                if (result instanceof RideDetailResponse detail) {
                    broadcastRideEvent("ride.joined", detail.ride(), actorId);
                }
            }
            case LEAVE_RIDE -> {
                if (result instanceof RideDetailResponse detail) {
                    broadcastRideEvent("ride.left", detail.ride(), actorId);
                }
            }
            case START_RIDE -> {
                if (result instanceof RideDetailResponse detail) {
                    broadcastRideEvent("ride.started", detail.ride(), actorId);
                }
            }
            case COMPLETE_RIDE -> {
                if (result instanceof RideDetailResponse detail) {
                    broadcastRideEvent("ride.completed", detail.ride(), actorId);
                }
            }
            case UPDATE_RIDER_PROFILE -> {
                if (result instanceof RiderProfileResponse profile) {
                    RiderSummaryDto summary = new RiderSummaryDto(
                            profile.id(),
                            profile.username(),
                            profile.displayName(),
                            profile.avatarUrl(),
                            profile.bikeModel(),
                            profile.onboardingCompleted(),
                            profile.createdAt()
                    );
                    domainEventSseHub.broadcastGlobal(newEvent(
                            "rider.updated",
                            profile.id(),
                            actorId,
                            null,
                            null,
                            summary
                    ));
                }
            }
            case UPDATE_RIDER_PREFERENCES -> {
                if (actorId != null) {
                    domainEventSseHub.pushToRiders(
                            List.of(actorId),
                            newEvent("rider.preferences_updated", actorId, actorId, null, null, null)
                    );
                }
            }
            case ADD_PREFERENCE_OPTION -> domainEventSseHub.broadcastGlobal(
                    newEvent("catalog.updated", null, actorId, null, null, null)
            );
            case SEND_FRIEND_REQUEST, RESPOND_FRIEND_REQUEST, REMOVE_FRIEND -> {
                if (result instanceof FriendshipStatusResponse fs && actorId != null) {
                    domainEventSseHub.pushToRiders(
                            List.of(actorId, fs.targetRiderId()),
                            newEvent(
                                    "friendship.updated",
                                    fs.targetRiderId(),
                                    actorId,
                                    fs.targetRiderId(),
                                    null,
                                    null
                            )
                    );
                }
            }
            case RESPOND_TRIP_CHANGE, MARK_NOTIFICATION_READ, MARK_ALL_NOTIFICATIONS_READ -> {
                if (actorId != null) {
                    Long rideId = (result instanceof NotificationDto n) ? n.rideId() : null;
                    domainEventSseHub.pushToRiders(
                            List.of(actorId),
                            newEvent("notifications.synced", rideId, actorId, null, null, null)
                    );
                }
            }
            case COMPLETE_SIGNUP, INVITE_FRIENDS_TO_RIDE -> {
                // Direct notifications already pushed via NotificationSseHub
            }
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onRidesAutoStarted(RidesAutoStartedEvent autoStarted) {
        if (autoStarted == null || autoStarted.rideIds() == null) {
            return;
        }
        for (Long rideId : autoStarted.rideIds()) {
            rideRepository.findRideSummaryById(rideId, null)
                    .ifPresent(summary -> broadcastRideEvent("ride.started", summary, null));
        }
    }

    private void broadcastRideEvent(String eventType, RideSummaryDto source, Long actorId) {
        RideSummaryDto viewerNeutral = sanitizeRideForBroadcast(source);
        domainEventSseHub.broadcastGlobal(newEvent(
                eventType,
                viewerNeutral.id(),
                actorId,
                null,
                viewerNeutral,
                null
        ));
    }

    /**
     * Strips caller-private flags ({@code joinedByMe}, {@code hostedByFriend}, {@code joinedFriend*})
     * before broadcasting over the global SSE stream so private social edges never leak to other viewers.
     */
    public static RideSummaryDto sanitizeRideForBroadcast(RideSummaryDto r) {
        return new RideSummaryDto(
                r.id(),
                r.creatorId(),
                r.hostUsername(),
                r.hostAvatarUrl(),
                r.title(),
                r.description(),
                r.routeSummary(),
                r.rideStyle(),
                r.distanceKm(),
                r.maxRiders(),
                r.participantCount(),
                r.stopCount(),
                false,
                r.status(),
                r.startTime(),
                r.tags(),
                false,
                0,
                List.of()
        );
    }

    private static DomainEventDto newEvent(
            String eventType,
            Long entityId,
            Long actorRiderId,
            Long targetRiderId,
            RideSummaryDto ride,
            RiderSummaryDto rider
    ) {
        return new DomainEventDto(
                UUID.randomUUID().toString(),
                eventType,
                entityId,
                actorRiderId,
                targetRiderId,
                ride,
                rider,
                Instant.now().toString()
        );
    }
}
