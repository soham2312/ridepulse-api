package com.ridepulse.api.service;

import com.ridepulse.api.dto.ApiDtos.CreateRideRequest;
import com.ridepulse.api.dto.ApiDtos.CreateRideStopRequest;
import com.ridepulse.api.dto.ApiDtos.RideDetailResponse;
import com.ridepulse.api.dto.ApiDtos.RideParticipantDto;
import com.ridepulse.api.dto.ApiDtos.RideStopDto;
import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.pipeline.EndpointPipelineSpec;
import com.ridepulse.api.pipeline.OperationType;
import com.ridepulse.api.pipeline.PipelineExecutor;
import com.ridepulse.api.repository.RideRepository;
import com.ridepulse.api.repository.RideRepository.InsertRideGraphCommand;
import com.ridepulse.api.repository.RideRepository.PreparedStopRow;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Set;

@Service
public class RideService {

    private static final Set<String> ALLOWED_STOP_TYPES = Set.of(
            "meetup", "fuel", "food", "viewpoint", "destination"
    );

    private record NormalizedRideFilter(String status, String optionCode) {}

    private final PipelineExecutor pipelineExecutor;
    private final RideRepository rideRepository;

    public RideService(PipelineExecutor pipelineExecutor, RideRepository rideRepository) {
        this.pipelineExecutor = pipelineExecutor;
        this.rideRepository = rideRepository;
    }

    public List<RideSummaryDto> listRides(String status, String optionCode, String authHeader) {
        return pipelineExecutor.execute(
                EndpointPipelineSpec.of("rides.list", OperationType.READ_ONLY)
                        .optionalAuth(authHeader)
                        .prepare(ctx -> {
                            String normStatus = (status == null || status.isBlank())
                                    ? "all"
                                    : status.trim().toLowerCase(Locale.ROOT);
                            String normOpt = (optionCode == null || optionCode.isBlank())
                                    ? null
                                    : optionCode.trim().toLowerCase(Locale.ROOT);
                            return new NormalizedRideFilter(normStatus, normOpt);
                        })
                        .executeDb(ctx -> rideRepository.findRides(
                                ctx.payload().status(),
                                ctx.payload().optionCode(),
                                ctx.callerRiderId()
                        ))
                        .build()
        );
    }

    public RideDetailResponse getRideDetail(Long rideId, String authHeader) {
        return pipelineExecutor.execute(
                EndpointPipelineSpec.of("rides.getDetail", OperationType.READ_ONLY)
                        .optionalAuth(authHeader)
                        .executeDb(ctx -> loadRideDetailOrThrow(rideId, ctx.callerRiderId()))
                        .build()
        );
    }

    public RideDetailResponse createRide(String authHeader, CreateRideRequest req) {
        return pipelineExecutor.execute(
                EndpointPipelineSpec.of("rides.create", OperationType.WRITE_TRANSACTIONAL)
                        .requireAuth(authHeader)
                        .prepare(ctx -> validateAndPrepareCreateRide(ctx.callerRiderId(), req))
                        .executeDb(ctx -> rideRepository.insertRideGraph(ctx.payload())
                                .orElseThrow(() -> new IllegalArgumentException(
                                        "One or more preference optionIds are invalid or inactive"
                                )))
                        .build()
        );
    }

    public RideDetailResponse joinRide(Long rideId, String authHeader) {
        return pipelineExecutor.execute(
                EndpointPipelineSpec.of("rides.join", OperationType.WRITE_TRANSACTIONAL)
                        .requireAuth(authHeader)
                        .executeDb(ctx -> {
                            Long riderId = ctx.callerRiderId();
                            RideSummaryDto ride = rideRepository.findRideSummaryById(rideId, riderId)
                                    .orElseThrow(() -> new NoSuchElementException("Ride not found"));

                            if (!"planned".equals(ride.status()) && !"active".equals(ride.status())) {
                                throw new IllegalArgumentException("Only upcoming or ongoing rides can be joined");
                            }
                            if (ride.joinedByMe()) {
                                return loadRideDetailOrThrow(rideId, riderId);
                            }
                            if (ride.maxRiders() != null && ride.participantCount() >= ride.maxRiders()) {
                                throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "This ride has reached its maximum rider capacity"
                                );
                            }

                            rideRepository.upsertParticipantJoined(rideId, riderId, "rider");
                            return loadRideDetailOrThrow(rideId, riderId);
                        })
                        .build()
        );
    }

    public RideDetailResponse leaveRide(Long rideId, String authHeader) {
        return pipelineExecutor.execute(
                EndpointPipelineSpec.of("rides.leave", OperationType.WRITE_TRANSACTIONAL)
                        .requireAuth(authHeader)
                        .executeDb(ctx -> {
                            Long riderId = ctx.callerRiderId();
                            RideSummaryDto ride = rideRepository.findRideSummaryById(rideId, riderId)
                                    .orElseThrow(() -> new NoSuchElementException("Ride not found"));

                            if (ride.creatorId().equals(riderId)) {
                                throw new IllegalArgumentException("The ride host cannot leave their own trip");
                            }

                            rideRepository.markParticipantLeft(rideId, riderId);
                            return loadRideDetailOrThrow(rideId, riderId);
                        })
                        .build()
        );
    }

    private RideDetailResponse loadRideDetailOrThrow(Long rideId, Long viewerRiderId) {
        RideSummaryDto summary = rideRepository.findRideSummaryById(rideId, viewerRiderId)
                .orElseThrow(() -> new NoSuchElementException("Ride not found"));
        List<RideParticipantDto> participants = rideRepository.findRideParticipants(rideId);
        List<RideStopDto> stops = rideRepository.findRideStops(rideId);
        return new RideDetailResponse(summary, participants, stops);
    }

    private static InsertRideGraphCommand validateAndPrepareCreateRide(
            Long creatorId,
            CreateRideRequest req
    ) {
        if (req == null || req.title() == null || req.title().isBlank()) {
            throw new IllegalArgumentException("Ride title is required");
        }
        if (req.routeSummary() == null || req.routeSummary().isBlank()) {
            throw new IllegalArgumentException("Route summary is required (e.g. Bangalore -> Coorg)");
        }
        if (req.startTime() == null || req.startTime().isBlank()) {
            throw new IllegalArgumentException("Start date/time is required");
        }

        Instant parsedStart;
        try {
            parsedStart = Instant.parse(req.startTime().trim());
        } catch (Exception ex) {
            throw new IllegalArgumentException(
                    "startTime must be an ISO-8601 timestamp (e.g. 2027-02-14T05:30:00Z)"
            );
        }

        if (req.maxRiders() != null && req.maxRiders() < 2) {
            throw new IllegalArgumentException("maxRiders must be at least 2");
        }
        if (req.distanceKm() != null && req.distanceKm() < 1) {
            throw new IllegalArgumentException("distanceKm must be greater than 0");
        }

        List<Long> uniqueOptionIds = req.optionIds() == null
                ? List.of()
                : req.optionIds().stream().distinct().toList();

        String rideStyle = (req.rideStyle() == null || req.rideStyle().isBlank())
                ? "touring"
                : req.rideStyle().trim().toLowerCase(Locale.ROOT);

        double startLat = req.startLat() != null ? req.startLat() : 12.9716;
        double startLng = req.startLng() != null ? req.startLng() : 77.5946;
        double endLat = req.endLat() != null ? req.endLat() : startLat;
        double endLng = req.endLng() != null ? req.endLng() : startLng;

        List<PreparedStopRow> preparedStops = new ArrayList<>();
        if (req.stops() != null) {
            int orderIndex = 1;
            for (CreateRideStopRequest stop : req.stops()) {
                if (stop.name() == null || stop.name().isBlank()) {
                    continue;
                }
                String rawType = stop.stopType() == null
                        ? ""
                        : stop.stopType().trim().toLowerCase(Locale.ROOT);
                String stopType = ALLOWED_STOP_TYPES.contains(rawType) ? rawType : "meetup";

                Timestamp arrivalTs = null;
                String arrivalIso = null;
                if (stop.plannedArrival() != null && !stop.plannedArrival().isBlank()) {
                    try {
                        Instant arrivalInstant = Instant.parse(stop.plannedArrival().trim());
                        arrivalTs = Timestamp.from(arrivalInstant);
                        arrivalIso = arrivalInstant.toString();
                    } catch (Exception ex) {
                        throw new IllegalArgumentException("Stop plannedArrival must be ISO-8601 timestamp");
                    }
                }

                preparedStops.add(new PreparedStopRow(
                        stop.name().trim(),
                        stopType,
                        stop.lat() != null ? stop.lat() : startLat,
                        stop.lng() != null ? stop.lng() : startLng,
                        orderIndex++,
                        arrivalTs,
                        arrivalIso
                ));
            }
        }

        return new InsertRideGraphCommand(
                creatorId,
                req.title().trim(),
                RiderValidator.trimToNull(req.description()),
                req.routeSummary().trim(),
                rideStyle,
                req.distanceKm(),
                parsedStart,
                startLat,
                startLng,
                endLat,
                endLng,
                req.maxRiders(),
                uniqueOptionIds,
                preparedStops
        );
    }
}
