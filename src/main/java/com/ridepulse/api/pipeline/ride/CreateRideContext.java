package com.ridepulse.api.pipeline.ride;

import com.ridepulse.api.dto.ApiDtos.CreateRideRequest;
import com.ridepulse.api.dto.ApiDtos.RideDetailResponse;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.core.BasePipelineContext;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.repository.RideRepository.PreparedStopRow;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public final class CreateRideContext extends BasePipelineContext<RideDetailResponse> {

    private final CreateRideRequest request;

    // Populated in BUILD_CONTEXT (100)
    private String trimmedTitle;
    private String trimmedDescription;
    private String trimmedRouteSummary;
    private String rawStartTime;
    private List<Long> uniqueOptionIds = List.of();

    // Populated in FETCH_DATA (200)
    private Optional<RiderSummaryDto> hostRider = Optional.empty();
    private List<String> activeOptionCodes = List.of();

    // Populated in PROCESS_AND_CALCULATE (400)
    private Instant parsedStartTime;
    private String normalizedRideStyle;
    private double startLat;
    private double startLng;
    private double endLat;
    private double endLng;
    private List<PreparedStopRow> preparedStops = List.of();

    public CreateRideContext(Long callerRiderId, CreateRideRequest request) {
        super(OperationType.CREATE_RIDE, callerRiderId);
        this.request = request;
    }

    public CreateRideRequest request() { return request; }

    public String trimmedTitle() { return trimmedTitle; }
    public void setTrimmedTitle(String trimmedTitle) { this.trimmedTitle = trimmedTitle; }

    public String trimmedDescription() { return trimmedDescription; }
    public void setTrimmedDescription(String trimmedDescription) { this.trimmedDescription = trimmedDescription; }

    public String trimmedRouteSummary() { return trimmedRouteSummary; }
    public void setTrimmedRouteSummary(String trimmedRouteSummary) { this.trimmedRouteSummary = trimmedRouteSummary; }

    public String rawStartTime() { return rawStartTime; }
    public void setRawStartTime(String rawStartTime) { this.rawStartTime = rawStartTime; }

    public List<Long> uniqueOptionIds() { return uniqueOptionIds; }
    public void setUniqueOptionIds(List<Long> uniqueOptionIds) { this.uniqueOptionIds = uniqueOptionIds; }

    public Optional<RiderSummaryDto> hostRider() { return hostRider; }
    public void setHostRider(Optional<RiderSummaryDto> hostRider) { this.hostRider = hostRider; }

    public List<String> activeOptionCodes() { return activeOptionCodes; }
    public void setActiveOptionCodes(List<String> activeOptionCodes) { this.activeOptionCodes = activeOptionCodes; }

    public Instant parsedStartTime() { return parsedStartTime; }
    public void setParsedStartTime(Instant parsedStartTime) { this.parsedStartTime = parsedStartTime; }

    public String normalizedRideStyle() { return normalizedRideStyle; }
    public void setNormalizedRideStyle(String normalizedRideStyle) { this.normalizedRideStyle = normalizedRideStyle; }

    public double startLat() { return startLat; }
    public void setStartLat(double startLat) { this.startLat = startLat; }

    public double startLng() { return startLng; }
    public void setStartLng(double startLng) { this.startLng = startLng; }

    public double endLat() { return endLat; }
    public void setEndLat(double endLat) { this.endLat = endLat; }

    public double endLng() { return endLng; }
    public void setEndLng(double endLng) { this.endLng = endLng; }

    public List<PreparedStopRow> preparedStops() { return preparedStops; }
    public void setPreparedStops(List<PreparedStopRow> preparedStops) { this.preparedStops = preparedStops; }
}
