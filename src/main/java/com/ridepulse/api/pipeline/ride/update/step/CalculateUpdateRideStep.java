package com.ridepulse.api.pipeline.ride.update.step;

import com.ridepulse.api.dto.ApiDtos.CreateRideStopRequest;
import com.ridepulse.api.dto.ApiDtos.FieldChangeDto;
import com.ridepulse.api.dto.ApiDtos.RideStopDto;
import com.ridepulse.api.dto.ApiDtos.UpdateRideRequest;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.update.UpdateRideContext;
import com.ridepulse.api.repository.RideRepository.ExistingRideRow;
import com.ridepulse.api.repository.RideRepository.PreparedStopRow;
import com.ridepulse.api.validation.RiderValidator;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class CalculateUpdateRideStep implements IPipelineStep<UpdateRideContext> {

    private static final Set<String> ALLOWED_STOP_TYPES = Set.of(
            "meetup", "fuel", "food", "viewpoint", "destination"
    );

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.UPDATE_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.PROCESS;
    }

    @Override
    public void execute(UpdateRideContext ctx) {
        ExistingRideRow existing = ctx.existingRide().orElseThrow();
        UpdateRideRequest req = ctx.request();

        String nextTitle = req.title() != null ? req.title().trim() : existing.title();
        String nextRoute = req.routeSummary() != null ? req.routeSummary().trim() : existing.routeSummary();
        String nextDesc = req.description() != null
                ? RiderValidator.trimToNull(req.description())
                : existing.description();
        String nextStyle = (req.rideStyle() != null && !req.rideStyle().isBlank())
                ? req.rideStyle().trim().toLowerCase(Locale.ROOT)
                : existing.rideStyle();
        Integer nextDistance = req.distanceKm() != null ? req.distanceKm() : existing.distanceKm();
        Integer nextMaxRiders = req.maxRiders() != null ? req.maxRiders() : existing.maxRiders();
        Instant nextStartTime = req.startTime() != null
                ? Instant.parse(req.startTime().trim())
                : existing.startTime();
        double nextStartLat = req.startLat() != null ? req.startLat() : existing.startLat();
        double nextStartLng = req.startLng() != null ? req.startLng() : existing.startLng();
        double nextEndLat = req.endLat() != null ? req.endLat() : existing.endLat();
        double nextEndLng = req.endLng() != null ? req.endLng() : existing.endLng();
        String nextStatus = req.status() != null
                ? req.status().trim().toLowerCase(Locale.ROOT)
                : existing.status();
        String nextHostPhone = req.hostPhone() != null
                ? RiderValidator.trimToNull(req.hostPhone())
                : existing.hostPhone();

        ctx.setTargetTitle(nextTitle);
        ctx.setTargetRouteSummary(nextRoute);
        ctx.setTargetDescription(nextDesc);
        ctx.setTargetRideStyle(nextStyle);
        ctx.setTargetDistanceKm(nextDistance);
        ctx.setTargetMaxRiders(nextMaxRiders);
        ctx.setTargetStartTime(nextStartTime);
        ctx.setTargetStartLat(nextStartLat);
        ctx.setTargetStartLng(nextStartLng);
        ctx.setTargetEndLat(nextEndLat);
        ctx.setTargetEndLng(nextEndLng);
        ctx.setTargetStatus(nextStatus);
        ctx.setTargetHostPhone(nextHostPhone);

        List<PreparedStopRow> nextStops = null;
        if (req.stops() != null) {
            nextStops = prepareStopRows(req.stops(), nextStartLat, nextStartLng);
            ctx.setPreparedStops(nextStops);
        }

        List<FieldChangeDto> diffs = new ArrayList<>();
        if (!Objects.equals(existing.title(), nextTitle)) {
            diffs.add(new FieldChangeDto("title", "Trip Title", existing.title(), nextTitle));
        }
        if (!Objects.equals(existing.routeSummary(), nextRoute)) {
            diffs.add(new FieldChangeDto("routeSummary", "Route", existing.routeSummary(), nextRoute));
        }
        if (!Objects.equals(existing.startTime(), nextStartTime)) {
            diffs.add(new FieldChangeDto(
                    "startTime", "Start Time", existing.startTime().toString(), nextStartTime.toString()
            ));
        }
        if (!Objects.equals(existing.rideStyle(), nextStyle)) {
            diffs.add(new FieldChangeDto("rideStyle", "Riding Pace", existing.rideStyle(), nextStyle));
        }
        if (!Objects.equals(existing.distanceKm(), nextDistance)) {
            diffs.add(new FieldChangeDto(
                    "distanceKm",
                    "Distance (km)",
                    existing.distanceKm() != null ? existing.distanceKm() + " km" : "Unset",
                    nextDistance != null ? nextDistance + " km" : "Unset"
            ));
        }
        if (!Objects.equals(existing.maxRiders(), nextMaxRiders)) {
            diffs.add(new FieldChangeDto(
                    "maxRiders",
                    "Max Riders",
                    existing.maxRiders() != null ? String.valueOf(existing.maxRiders()) : "Unlimited",
                    nextMaxRiders != null ? String.valueOf(nextMaxRiders) : "Unlimited"
            ));
        }
        if (!Objects.equals(existing.description(), nextDesc)) {
            diffs.add(new FieldChangeDto(
                    "description",
                    "Trip Notes",
                    existing.description() != null ? existing.description() : "None",
                    nextDesc != null ? nextDesc : "None"
            ));
        }
        if (nextStops != null) {
            String oldStops = formatExistingStops(ctx.existingStops());
            String newStops = formatPreparedStops(nextStops);
            if (!Objects.equals(oldStops, newStops)) {
                diffs.add(new FieldChangeDto("stops", "Planned Stops", oldStops, newStops));
            }
        }
        if (!Objects.equals(existing.status(), nextStatus)) {
            diffs.add(new FieldChangeDto("status", "Trip Status", existing.status(), nextStatus));
        }

        boolean phoneChanged = !Objects.equals(existing.hostPhone(), nextHostPhone);
        boolean tagsProvided = ctx.uniqueOptionIds() != null;
        if (diffs.isEmpty() && ctx.trimmedHostNote() == null && !phoneChanged && !tagsProvided) {
            throw new IllegalArgumentException("No trip changes or host note provided");
        }

        ctx.setFieldChanges(diffs);

        if ("completed".equals(nextStatus)) {
            ctx.setShouldFanOutNotifications(false);
        } else if ("cancelled".equals(nextStatus)) {
            ctx.setShouldFanOutNotifications(true);
            ctx.setNotificationChangeType("TRIP_CANCELLED");
            ctx.setNotificationInitialAgreementStatus("NONE");
            ctx.setNotificationTitle("Trip Cancelled: " + nextTitle);
            String noteSuffix = ctx.trimmedHostNote() != null
                    ? " Host note: \"" + ctx.trimmedHostNote() + "\""
                    : "";
            ctx.setNotificationMessage("@" + existing.hostUsername() + " cancelled this trip." + noteSuffix);
        } else if (!diffs.isEmpty() || ctx.trimmedHostNote() != null) {
            ctx.setShouldFanOutNotifications(true);
            ctx.setNotificationChangeType("TRIP_UPDATED");
            ctx.setNotificationInitialAgreementStatus("PENDING");
            ctx.setNotificationTitle("Trip Updated: " + nextTitle);
            String changedLabels = diffs.stream().map(FieldChangeDto::label).collect(Collectors.joining(", "));
            String summaryClause = !changedLabels.isEmpty()
                    ? "updated " + changedLabels
                    : "posted a trip update";
            ctx.setNotificationMessage(
                    "@" + existing.hostUsername() + " " + summaryClause
                            + ". Please confirm if you agree to the changes or request a callback."
            );
        }
    }

    private static List<PreparedStopRow> prepareStopRows(
            List<CreateRideStopRequest> rawStops,
            double defaultLat,
            double defaultLng
    ) {
        List<PreparedStopRow> stops = new ArrayList<>();
        int orderIndex = 1;
        for (CreateRideStopRequest stop : rawStops) {
            if (stop == null || stop.name() == null || stop.name().isBlank()) {
                continue;
            }
            String rawType = stop.stopType() == null ? "" : stop.stopType().trim().toLowerCase(Locale.ROOT);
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
                    stop.lat() != null ? stop.lat() : defaultLat,
                    stop.lng() != null ? stop.lng() : defaultLng,
                    orderIndex++,
                    arrivalTs,
                    arrivalIso
            ));
        }
        return stops;
    }

    private static String formatExistingStops(List<RideStopDto> stops) {
        if (stops == null || stops.isEmpty()) return "None";
        return stops.stream().map(s -> s.name() + " (" + s.stopType() + ")").collect(Collectors.joining(" -> "));
    }

    private static String formatPreparedStops(List<PreparedStopRow> stops) {
        if (stops == null || stops.isEmpty()) return "None";
        return stops.stream().map(s -> s.name() + " (" + s.stopType() + ")").collect(Collectors.joining(" -> "));
    }
}
