package com.ridepulse.api.pipeline.rider;

import com.ridepulse.api.dto.ApiDtos.RiderPreferenceDto;
import com.ridepulse.api.pipeline.core.BasePipelineContext;
import com.ridepulse.api.pipeline.core.OperationType;

import java.util.List;

public final class UpdateRiderPreferencesContext extends BasePipelineContext<List<RiderPreferenceDto>> {

    private final List<Long> requestedOptionIds;

    // Populated in BUILD_CONTEXT (100)
    private List<Long> uniqueOptionIds = List.of();

    // Populated in FETCH_DATA (200)
    private int activeOptionCount;

    public UpdateRiderPreferencesContext(Long callerRiderId, List<Long> requestedOptionIds) {
        super(OperationType.UPDATE_RIDER_PREFERENCES, callerRiderId);
        this.requestedOptionIds = requestedOptionIds;
    }

    public List<Long> requestedOptionIds() { return requestedOptionIds; }

    public List<Long> uniqueOptionIds() { return uniqueOptionIds; }
    public void setUniqueOptionIds(List<Long> uniqueOptionIds) { this.uniqueOptionIds = uniqueOptionIds; }

    public int activeOptionCount() { return activeOptionCount; }
    public void setActiveOptionCount(int activeOptionCount) { this.activeOptionCount = activeOptionCount; }
}
