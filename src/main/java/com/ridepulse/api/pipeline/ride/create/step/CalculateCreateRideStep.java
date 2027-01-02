package com.ridepulse.api.pipeline.ride.create.step;

import com.ridepulse.api.dto.ApiDtos.CreateRideRequest;
import com.ridepulse.api.dto.ApiDtos.CreateRideStopRequest;
import com.ridepulse.api.pipeline.core.IPipelineStep;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.pipeline.core.PipelineOrder;
import com.ridepulse.api.pipeline.ride.create.CreateRideContext;
import com.ridepulse.api.repository.RideRepository.PreparedStopRow;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Component
public class CalculateCreateRideStep implements IPipelineStep<CreateRideContext> {

    private static final Set<String> ALLOWED_STOP_TYPES = Set.of(
            "meetup", "fuel", "food", "viewpoint", "destination"
    );

    @Override
    public Set<OperationType> supportedOperations() {
        return Set.of(OperationType.CREATE_RIDE);
    }

    @Override
    public int order() {
        return PipelineOrder.PROCESS;
    }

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
}
