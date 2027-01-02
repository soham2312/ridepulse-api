package com.ridepulse.api.pipeline.rider.prefs;

import com.ridepulse.api.dto.ApiDtos.RiderPreferenceDto;
import com.ridepulse.api.dto.ApiDtos.UpdatePreferencesRequest;
import com.ridepulse.api.pipeline.core.BasePipelineContext;
import com.ridepulse.api.pipeline.core.OperationType;

import java.util.List;

public final class UpdateRiderPreferencesContext extends BasePipelineContext<List<RiderPreferenceDto>> {

    private final UpdatePreferencesRequest request;
    private List<Long> uniqueOptionIds = List.of();
    private int activeOptionCount;

    public UpdateRiderPreferencesContext(UpdateRiderPreferencesCommand command) {
        super(OperationType.UPDATE_RIDER_PREFERENCES, command.authHeader());
        this.request = command.request();
    }

    public UpdatePreferencesRequest request() {
        return request;
    }

    public List<Long> uniqueOptionIds() {
        return uniqueOptionIds;
    }

    public void setUniqueOptionIds(List<Long> uniqueOptionIds) {
        this.uniqueOptionIds = uniqueOptionIds;
    }

    public int activeOptionCount() {
        return activeOptionCount;
    }

    public void setActiveOptionCount(int activeOptionCount) {
        this.activeOptionCount = activeOptionCount;
    }
}
