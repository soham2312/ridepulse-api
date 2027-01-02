package com.ridepulse.api.pipeline.ride.create;

import com.ridepulse.api.dto.ApiDtos.CreateRideRequest;
import com.ridepulse.api.dto.ApiDtos.CreateRideStopRequest;
import com.ridepulse.api.dto.ApiDtos.RideDetailResponse;
import com.ridepulse.api.dto.ApiDtos.RideParticipantDto;
import com.ridepulse.api.dto.ApiDtos.RideSummaryDto;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.core.AuthenticateCallerStep;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.IWritePipeline;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.ValidationStep;
import com.ridepulse.api.repository.PreferenceRepository;
import com.ridepulse.api.repository.RideRepository;
import com.ridepulse.api.repository.RideRepository.PreparedStopRow;
import com.ridepulse.api.repository.RiderRepository;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Explicit ordered write pipeline for {@link OperationType#CREATE_RIDE}.
 * All steps execute atomically inside {@link com.ridepulse.api.pipeline.core.WritePipelineOrchestrator}.
 */
@Component
public class CreateRidePipeline
        implements IWritePipeline<CreateRideCommand, CreateRideContext, RideDetailResponse> {

    private static final Set<String> ALLOWED_STOP_TYPES = Set.of(
            "meetup", "fuel", "food", "viewpoint", "destination"
    );

    private final AuthenticateCallerStep authenticateCallerStep;
    private final ValidationStep validationStep;
    private final RiderRepository riderRepository;
    private final PreferenceRepository preferenceRepository;
    private final RideRepository rideRepository;

    public CreateRidePipeline(
            AuthenticateCallerStep authenticateCallerStep,
            ValidationStep validationStep,
            RiderRepository riderRepository,
            PreferenceRepository preferenceRepository,
            RideRepository rideRepository
    ) {
        this.authenticateCallerStep = authenticateCallerStep;
        this.validationStep = validationStep;
        this.riderRepository = riderRepository;
        this.preferenceRepository = preferenceRepository;
        this.rideRepository = rideRepository;
    }

    @Override
    public OperationType operationType() {
        return OperationType.CREATE_RIDE;
    }

    @Override
    public CreateRideContext initContext(CreateRideCommand command) {
        return new CreateRideContext(command);
    }

    @Override
    public List<IPipelineStep<? super CreateRideContext>> steps() {
        return List.of(
                authenticateCallerStep,          // 1. Authenticate caller riderId
                this::buildContext,              // 2. Build & normalize context fields
                this::fetchData,                 // 3. Fetch host rider & active preference options
                validationStep,                  // 4. Run ordered IValidators via ValidatorFactory
                this::calculateAndProcess,       // 5. Calculate coordinates, style & stop rows
                this::insertRide,                // 6a. Fine-grained write: public.rides
                this::insertHostParticipant,     // 6b. Fine-grained write: public.ride_participants
                this::insertRideTags,            // 6c. Fine-grained write: public.ride_preference_tags
                this::insertRideStops,           // 6d. Fine-grained write: public.ride_stops
                this::assembleResult             // 7. Assemble final RideDetailResponse
        );
    }

    private void buildContext(CreateRideContext ctx) {
        CreateRideRequest req = ctx.request();
        ctx.setTrimmedTitle(req != null && req.title() != null ? req.title().trim() : "");
        ctx.setTrimmedRouteSummary(req != null && req.routeSummary() != null ? req.routeSummary().trim() : "");
        ctx.setTrimmedDescription(req != null ? RiderValidator.trimToNull(req.description()) : null);
        ctx.setRawStartTime(req != null && req.startTime() != null ? req.startTime().trim() : "");
        List<Long> opts = (req == null || req.optionIds() == null)
                ? List.of()
                : req.optionIds().stream().distinct().toList();
        ctx.setUniqueOptionIds(opts);
    }

    private void fetchData(CreateRideContext ctx) {
        ctx.setHostRider(riderRepository.findById(ctx.callerRiderId()));
        if (!ctx.uniqueOptionIds().isEmpty()) {
            ctx.setActiveOptionCodes(preferenceRepository.findActiveOptionCodesByIds(ctx.uniqueOptionIds()));
        }
    }

    private void calculateAndProcess(CreateRideContext ctx) {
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

    private void insertRide(CreateRideContext ctx) {
        CreateRideRequest req = ctx.request();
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
        ctx.setCreatedRideId(rideId);
    }

    private void insertHostParticipant(CreateRideContext ctx) {
        String joinedAt = rideRepository.insertHostParticipantReturningJoinedAt(
                ctx.createdRideId(),
                ctx.callerRiderId()
        );
        ctx.setHostJoinedAt(joinedAt);
    }

    private void insertRideTags(CreateRideContext ctx) {
        rideRepository.insertRideTagsBatch(ctx.createdRideId(), ctx.uniqueOptionIds());
    }

    private void insertRideStops(CreateRideContext ctx) {
        ctx.setInsertedStops(rideRepository.insertRideStopsBatch(ctx.createdRideId(), ctx.preparedStops()));
    }

    private void assembleResult(CreateRideContext ctx) {
        RiderSummaryDto host = ctx.hostRider().orElseThrow();
        CreateRideRequest req = ctx.request();

        RideSummaryDto summary = new RideSummaryDto(
                ctx.createdRideId(),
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
                ctx.insertedStops().size(),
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
                ctx.hostJoinedAt()
        );

        ctx.setResult(new RideDetailResponse(summary, List.of(hostParticipant), ctx.insertedStops()));
    }
}
