package com.ridepulse.api.pipeline.ride.create;

import com.ridepulse.api.dto.ApiDtos.CreateRideRequest;
import com.ridepulse.api.dto.ApiDtos.RideDetailResponse;
import com.ridepulse.api.dto.ApiDtos.RideStopDto;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.core.BasePipelineContext;
import com.ridepulse.api.pipeline.core.OperationType;
import com.ridepulse.api.repository.RideRepository.PreparedStopRow;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public final class CreateRideContext extends BasePipelineContext<RideDetailResponse> {

    private final CreateRideRequest request;

    // Built in BuildContextStep
    private String trimmedTitle;
    private String trimmedDescription;
    private String trimmedRouteSummary;
    private String rawStartTime;
    private String trimmedHostPhone;
    private List<Long> uniqueOptionIds = List.of();

    // Fetched in FetchDataStep
    private Optional<RiderSummaryDto> hostRider = Optional.empty();
    private List<String> activeOptionCodes = List.of();

    // Calculated in CalculateStep
    private Instant parsedStartTime;
    private String normalizedRideStyle;
    private double startLat;
    private double startLng;
    private double endLat;
    private double endLng;
    private List<PreparedStopRow> preparedStops = List.of();

    // Populated by fine-grained persistence steps
    private Long createdRideId;
    private String hostJoinedAt;
    private List<RideStopDto> insertedStops = List.of();

    public CreateRideContext(CreateRideCommand command) {
        super(OperationType.CREATE_RIDE, command.authHeader());
        this.request = command.request();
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

    public String trimmedHostPhone() { return trimmedHostPhone; }
    public void setTrimmedHostPhone(String trimmedHostPhone) { this.trimmedHostPhone = trimmedHostPhone; }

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

    public Long createdRideId() { return createdRideId; }
    public void setCreatedRideId(Long createdRideId) { this.createdRideId = createdRideId; }

    public String hostJoinedAt() { return hostJoinedAt; }
    public void setHostJoinedAt(String hostJoinedAt) { this.hostJoinedAt = hostJoinedAt; }

    public List<RideStopDto> insertedStops() { return insertedStops; }
    public void setInsertedStops(List<RideStopDto> insertedStops) { this.insertedStops = insertedStops; }
}
