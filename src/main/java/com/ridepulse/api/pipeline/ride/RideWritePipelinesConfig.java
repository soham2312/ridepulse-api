package com.ridepulse.api.pipeline.ride;

import com.ridepulse.api.dto.ApiDtos.CreateRideRequest;
import com.ridepulse.api.dto.ApiDtos.CreateRideStopRequest;
import com.ridepulse.api.dto.ApiDtos.RideDetailResponse;
import com.ridepulse.api.dto.ApiDtos.RideParticipantDto;
import com.ridepulse.api.dto.ApiDtos.RideStopDto;
import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.IValidator;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineStageOrder;
import com.ridepulse.api.repository.PreferenceRepository;
import com.ridepulse.api.repository.RideRepository;
import com.ridepulse.api.repository.RideRepository.PreparedStopRow;
import com.ridepulse.api.repository.RiderRepository;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Set;

@Configuration
public class RideWritePipelinesConfig {

    private static final Set<String> ALLOWED_STOP_TYPES = Set.of(
            "meetup", "fuel", "food", "viewpoint", "destination"
    );

    // =========================================================================
    // OperationType.CREATE_RIDE
    // =========================================================================

    @Bean
    public IPipelineStep<CreateRideContext> createRideBuildContextStep() {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return PipelineStageOrder.BUILD_CONTEXT; }
            @Override
            public void execute(CreateRideContext ctx) {
                CreateRideRequest req = ctx.request();
                ctx.setTrimmedTitle(req != null && req.title() != null ? req.title().trim() : "");
                ctx.setTrimmedRouteSummary(
                        req != null && req.routeSummary() != null ? req.routeSummary().trim() : ""
                );
                ctx.setTrimmedDescription(
                        req != null ? RiderValidator.trimToNull(req.description()) : null
                );
                ctx.setRawStartTime(req != null && req.startTime() != null ? req.startTime().trim() : "");
                List<Long> opts = (req == null || req.optionIds() == null)
                        ? List.of()
                        : req.optionIds().stream().distinct().toList();
                ctx.setUniqueOptionIds(opts);
            }
        };
    }

    @Bean
    public IPipelineStep<CreateRideContext> createRideFetchDataStep(
            RiderRepository riderRepository,
            PreferenceRepository preferenceRepository
    ) {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return PipelineStageOrder.FETCH_DATA; }
            @Override
            public void execute(CreateRideContext ctx) {
                ctx.setHostRider(riderRepository.findById(ctx.callerRiderId()));
                if (!ctx.uniqueOptionIds().isEmpty()) {
                    ctx.setActiveOptionCodes(
                            preferenceRepository.findActiveOptionCodesByIds(ctx.uniqueOptionIds())
                    );
                }
            }
        };
    }

    @Bean
    public IValidator<CreateRideContext> createRideRequiredFieldsValidator() {
        return new IValidator<>() {
            @Override public OperationType supportedOperation() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return 10; }
            @Override
            public void validate(CreateRideContext ctx) {
                if (ctx.trimmedTitle().isEmpty()) {
                    throw new IllegalArgumentException("Ride title is required");
                }
                if (ctx.trimmedRouteSummary().isEmpty()) {
                    throw new IllegalArgumentException("Route summary is required (e.g. Bangalore -> Coorg)");
                }
                if (ctx.rawStartTime().isEmpty()) {
                    throw new IllegalArgumentException("Start date/time is required");
                }
            }
        };
    }

    @Bean
    public IValidator<CreateRideContext> createRideStartTimeIsoValidator() {
        return new IValidator<>() {
            @Override public OperationType supportedOperation() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return 20; }
            @Override
            public void validate(CreateRideContext ctx) {
                try {
                    Instant.parse(ctx.rawStartTime());
                } catch (Exception ex) {
                    throw new IllegalArgumentException(
                            "startTime must be an ISO-8601 timestamp (e.g. 2027-02-14T05:30:00Z)"
                    );
                }
            }
        };
    }

    @Bean
    public IValidator<CreateRideContext> createRideTelemetryBoundsValidator() {
        return new IValidator<>() {
            @Override public OperationType supportedOperation() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return 30; }
            @Override
            public void validate(CreateRideContext ctx) {
                CreateRideRequest req = ctx.request();
                if (req.maxRiders() != null && req.maxRiders() < 2) {
                    throw new IllegalArgumentException("maxRiders must be at least 2");
                }
                if (req.distanceKm() != null && req.distanceKm() < 1) {
                    throw new IllegalArgumentException("distanceKm must be greater than 0");
                }
            }
        };
    }

    @Bean
    public IValidator<CreateRideContext> createRideStopsTimestampValidator() {
        return new IValidator<>() {
            @Override public OperationType supportedOperation() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return 40; }
            @Override
            public void validate(CreateRideContext ctx) {
                if (ctx.request().stops() == null) {
                    return;
                }
                for (CreateRideStopRequest stop : ctx.request().stops()) {
                    if (stop == null || stop.name() == null || stop.name().isBlank()) {
                        continue;
                    }
                    if (stop.plannedArrival() != null && !stop.plannedArrival().isBlank()) {
                        try {
                            Instant.parse(stop.plannedArrival().trim());
                        } catch (Exception ex) {
                            throw new IllegalArgumentException("Stop plannedArrival must be ISO-8601 timestamp");
                        }
                    }
                }
            }
        };
    }

    @Bean
    public IValidator<CreateRideContext> createRideHostAndOptionsActiveValidator() {
        return new IValidator<>() {
            @Override public OperationType supportedOperation() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return 50; }
            @Override
            public void validate(CreateRideContext ctx) {
                if (ctx.hostRider().isEmpty()) {
                    throw new NoSuchElementException("Rider not found");
                }
                if (ctx.activeOptionCodes().size() != ctx.uniqueOptionIds().size()) {
                    throw new IllegalArgumentException(
                            "One or more preference optionIds are invalid or inactive"
                    );
                }
            }
        };
    }

    @Bean
    public IPipelineStep<CreateRideContext> createRideProcessStep() {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return PipelineStageOrder.PROCESS_AND_CALCULATE; }
            @Override
            public void execute(CreateRideContext ctx) {
                CreateRideRequest req = ctx.request();
                ctx.setParsedStartTime(Instant.parse(ctx.rawStartTime()));

                String style = (req.rideStyle() == null || req.rideStyle().isBlank())
                        ? "touring"
                        : req.rideStyle().trim().toLowerCase(Locale.ROOT);
                ctx.setNormalizedRideStyle(style);

                double sLat = req.startLat() != null ? req.startLat() : 12.9716;
                double sLng = req.startLng() != null ? req.startLng() : 77.5946;
                double eLat = req.endLat() != null ? req.endLat() : sLat;
                double eLng = req.endLng() != null ? req.endLng() : sLng;
                ctx.setStartLat(sLat);
                ctx.setStartLng(sLng);
                ctx.setEndLat(eLat);
                ctx.setEndLng(eLng);

                List<PreparedStopRow> stops = new ArrayList<>();
                if (req.stops() != null) {
                    int orderIndex = 1;
                    for (CreateRideStopRequest stop : req.stops()) {
                        if (stop == null || stop.name() == null || stop.name().isBlank()) {
                            continue;
                        }
                        String rawType = stop.stopType() == null
                                ? ""
                                : stop.stopType().trim().toLowerCase(Locale.ROOT);
                        String stopType = ALLOWED_STOP_TYPES.contains(rawType) ? rawType : "meetup";

                        Timestamp arrivalTs = null;
                        String arrivalIso = null;
                        if (stop.plannedArrival() != null && !stop.plannedArrival().isBlank()) {
                            Instant arrivalInstant = Instant.parse(stop.plannedArrival().trim());
                            arrivalTs = Timestamp.from(arrivalInstant);
                            arrivalIso = arrivalInstant.toString();
                        }

                        stops.add(new PreparedStopRow(
                                stop.name().trim(),
                                stopType,
                                stop.lat() != null ? stop.lat() : sLat,
                                stop.lng() != null ? stop.lng() : sLng,
                                orderIndex++,
                                arrivalTs,
                                arrivalIso
                        ));
                    }
                }
                ctx.setPreparedStops(stops);
            }
        };
    }

    @Bean
    public IPipelineStep<CreateRideContext> createRidePersistStep(RideRepository rideRepository) {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.CREATE_RIDE; }
            @Override public int order() { return PipelineStageOrder.PERSIST_WRITES; }
            @Override
            public void execute(CreateRideContext ctx) {
                RiderSummaryDto host = ctx.hostRider().orElseThrow();
                CreateRideRequest req = ctx.request();

                // Fine-grained Write 1: Insert core ride row
                Long rideId = rideRepository.insertRide(
                        ctx.callerRiderId(),
                        ctx.trimmedTitle(),
                        ctx.trimmedDescription(),
                        ctx.trimmedRouteSummary(),
                        ctx.normalizedRideStyle(),
                        req.distanceKm(),
                        ctx.parsedStartTime(),
                        ctx.startLat(),
                        ctx.startLng(),
                        ctx.endLat(),
                        ctx.endLng(),
                        req.maxRiders()
                );
                if (rideId == null) {
                    throw new IllegalStateException("Failed to create ride");
                }

                // Fine-grained Write 2: Register creator as host in ride_participants
                String hostJoinedAt = rideRepository.insertHostParticipantReturningJoinedAt(
                        rideId,
                        ctx.callerRiderId()
                );

                // Fine-grained Write 3: Bulk-insert ride preference tags
                rideRepository.insertRideTagsBatch(rideId, ctx.uniqueOptionIds());

                // Fine-grained Write 4: Bulk-insert planned ride stops
                List<RideStopDto> insertedStops = rideRepository.insertRideStopsBatch(
                        rideId,
                        ctx.preparedStops()
                );

                RideSummaryDto summary = new RideSummaryDto(
                        rideId,
                        ctx.callerRiderId(),
                        host.username(),
                        host.avatarUrl(),
                        ctx.trimmedTitle(),
                        ctx.trimmedDescription(),
                        ctx.trimmedRouteSummary(),
                        ctx.normalizedRideStyle(),
                        req.distanceKm(),
                        req.maxRiders(),
                        1,
                        insertedStops.size(),
                        true,
                        "planned",
                        ctx.parsedStartTime().toString(),
                        ctx.activeOptionCodes()
                );

                RideParticipantDto hostParticipant = new RideParticipantDto(
                        ctx.callerRiderId(),
                        host.username(),
                        host.displayName(),
                        host.avatarUrl(),
                        host.bikeModel(),
                        "host",
                        hostJoinedAt
                );

                ctx.setResult(new RideDetailResponse(summary, List.of(hostParticipant), insertedStops));
            }
        };
    }

    // =========================================================================
    // OperationType.JOIN_RIDE
    // =========================================================================

    @Bean
    public IPipelineStep<JoinRideContext> joinRideBuildContextStep() {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.JOIN_RIDE; }
            @Override public int order() { return PipelineStageOrder.BUILD_CONTEXT; }
            @Override
            public void execute(JoinRideContext ctx) {
                // Initial context carries rideId & callerRiderId
            }
        };
    }

    @Bean
    public IPipelineStep<JoinRideContext> joinRideFetchDataStep(RideRepository rideRepository) {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.JOIN_RIDE; }
            @Override public int order() { return PipelineStageOrder.FETCH_DATA; }
            @Override
            public void execute(JoinRideContext ctx) {
                ctx.setExistingRide(rideRepository.findRideSummaryById(ctx.rideId(), ctx.callerRiderId()));
            }
        };
    }

    @Bean
    public IValidator<JoinRideContext> joinRideExistsValidator() {
        return new IValidator<>() {
            @Override public OperationType supportedOperation() { return OperationType.JOIN_RIDE; }
            @Override public int order() { return 10; }
            @Override
            public void validate(JoinRideContext ctx) {
                if (ctx.existingRide().isEmpty()) {
                    throw new NoSuchElementException("Ride not found");
                }
            }
        };
    }

    @Bean
    public IValidator<JoinRideContext> joinRideStatusValidator() {
        return new IValidator<>() {
            @Override public OperationType supportedOperation() { return OperationType.JOIN_RIDE; }
            @Override public int order() { return 20; }
            @Override
            public void validate(JoinRideContext ctx) {
                RideSummaryDto ride = ctx.existingRide().orElseThrow();
                if (!"planned".equals(ride.status()) && !"active".equals(ride.status())) {
                    throw new IllegalArgumentException("Only upcoming or ongoing rides can be joined");
                }
            }
        };
    }

    @Bean
    public IValidator<JoinRideContext> joinRideCapacityValidator() {
        return new IValidator<>() {
            @Override public OperationType supportedOperation() { return OperationType.JOIN_RIDE; }
            @Override public int order() { return 30; }
            @Override
            public void validate(JoinRideContext ctx) {
                RideSummaryDto ride = ctx.existingRide().orElseThrow();
                if (!ride.joinedByMe()
                        && ride.maxRiders() != null
                        && ride.participantCount() >= ride.maxRiders()) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "This ride has reached its maximum rider capacity"
                    );
                }
            }
        };
    }

    @Bean
    public IPipelineStep<JoinRideContext> joinRideProcessStep() {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.JOIN_RIDE; }
            @Override public int order() { return PipelineStageOrder.PROCESS_AND_CALCULATE; }
            @Override
            public void execute(JoinRideContext ctx) {
                ctx.setAlreadyJoined(ctx.existingRide().orElseThrow().joinedByMe());
            }
        };
    }

    @Bean
    public IPipelineStep<JoinRideContext> joinRidePersistStep(RideRepository rideRepository) {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.JOIN_RIDE; }
            @Override public int order() { return PipelineStageOrder.PERSIST_WRITES; }
            @Override
            public void execute(JoinRideContext ctx) {
                if (!ctx.isAlreadyJoined()) {
                    rideRepository.upsertParticipantJoined(ctx.rideId(), ctx.callerRiderId(), "rider");
                }
                ctx.setResult(loadFullDetail(rideRepository, ctx.rideId(), ctx.callerRiderId()));
            }
        };
    }

    // =========================================================================
    // OperationType.LEAVE_RIDE
    // =========================================================================

    @Bean
    public IPipelineStep<LeaveRideContext> leaveRideBuildContextStep() {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.LEAVE_RIDE; }
            @Override public int order() { return PipelineStageOrder.BUILD_CONTEXT; }
            @Override
            public void execute(LeaveRideContext ctx) {
                // Initial context carries rideId & callerRiderId
            }
        };
    }

    @Bean
    public IPipelineStep<LeaveRideContext> leaveRideFetchDataStep(RideRepository rideRepository) {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.LEAVE_RIDE; }
            @Override public int order() { return PipelineStageOrder.FETCH_DATA; }
            @Override
            public void execute(LeaveRideContext ctx) {
                ctx.setExistingRide(rideRepository.findRideSummaryById(ctx.rideId(), ctx.callerRiderId()));
            }
        };
    }

    @Bean
    public IValidator<LeaveRideContext> leaveRideExistsValidator() {
        return new IValidator<>() {
            @Override public OperationType supportedOperation() { return OperationType.LEAVE_RIDE; }
            @Override public int order() { return 10; }
            @Override
            public void validate(LeaveRideContext ctx) {
                if (ctx.existingRide().isEmpty()) {
                    throw new NoSuchElementException("Ride not found");
                }
            }
        };
    }

    @Bean
    public IValidator<LeaveRideContext> leaveRideHostCannotLeaveValidator() {
        return new IValidator<>() {
            @Override public OperationType supportedOperation() { return OperationType.LEAVE_RIDE; }
            @Override public int order() { return 20; }
            @Override
            public void validate(LeaveRideContext ctx) {
                RideSummaryDto ride = ctx.existingRide().orElseThrow();
                if (ride.creatorId().equals(ctx.callerRiderId())) {
                    throw new IllegalArgumentException("The ride host cannot leave their own trip");
                }
            }
        };
    }

    @Bean
    public IPipelineStep<LeaveRideContext> leaveRideProcessStep() {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.LEAVE_RIDE; }
            @Override public int order() { return PipelineStageOrder.PROCESS_AND_CALCULATE; }
            @Override
            public void execute(LeaveRideContext ctx) {
                // Domain guard passed
            }
        };
    }

    @Bean
    public IPipelineStep<LeaveRideContext> leaveRidePersistStep(RideRepository rideRepository) {
        return new IPipelineStep<>() {
            @Override public OperationType supportedOperation() { return OperationType.LEAVE_RIDE; }
            @Override public int order() { return PipelineStageOrder.PERSIST_WRITES; }
            @Override
            public void execute(LeaveRideContext ctx) {
                rideRepository.markParticipantLeft(ctx.rideId(), ctx.callerRiderId());
                ctx.setResult(loadFullDetail(rideRepository, ctx.rideId(), ctx.callerRiderId()));
            }
        };
    }

    private static RideDetailResponse loadFullDetail(
            RideRepository rideRepository,
            Long rideId,
            Long viewerRiderId
    ) {
        RideSummaryDto summary = rideRepository.findRideSummaryById(rideId, viewerRiderId)
                .orElseThrow(() -> new NoSuchElementException("Ride not found"));
        List<RideParticipantDto> participants = rideRepository.findRideParticipants(rideId);
        List<RideStopDto> stops = rideRepository.findRideStops(rideId);
        return new RideDetailResponse(summary, participants, stops);
    }
}
