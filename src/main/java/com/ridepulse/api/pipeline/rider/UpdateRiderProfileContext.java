package com.ridepulse.api.pipeline.rider;

import com.ridepulse.api.dto.ApiDtos.RiderProfileResponse;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.dto.ApiDtos.UpdateRiderRequest;
import com.ridepulse.api.pipeline.core.BasePipelineContext;
import com.ridepulse.api.pipeline.core.OperationType;

import java.util.Optional;

public final class UpdateRiderProfileContext extends BasePipelineContext<RiderProfileResponse> {

    private final UpdateRiderRequest request;

    // Populated in BUILD_CONTEXT (100)
    private String rawUsername;
    private boolean keepExistingAvatar;
    private String rawAvatarInput;

    // Populated in FETCH_DATA (200)
    private Optional<RiderSummaryDto> currentRider = Optional.empty();
    private boolean usernameTakenByOther;

    // Populated in PROCESS_AND_CALCULATE (400)
    private String normalizedUsername;
    private String resolvedDisplayName;
    private String resolvedAvatarUrl;
    private String resolvedBikeModel;

    public UpdateRiderProfileContext(Long callerRiderId, UpdateRiderRequest request) {
        super(OperationType.UPDATE_RIDER_PROFILE, callerRiderId);
        this.request = request;
    }

    public UpdateRiderRequest request() { return request; }

    public String rawUsername() { return rawUsername; }
    public void setRawUsername(String rawUsername) { this.rawUsername = rawUsername; }

    public boolean keepExistingAvatar() { return keepExistingAvatar; }
    public void setKeepExistingAvatar(boolean keepExistingAvatar) { this.keepExistingAvatar = keepExistingAvatar; }

    public String rawAvatarInput() { return rawAvatarInput; }
    public void setRawAvatarInput(String rawAvatarInput) { this.rawAvatarInput = rawAvatarInput; }

    public Optional<RiderSummaryDto> currentRider() { return currentRider; }
    public void setCurrentRider(Optional<RiderSummaryDto> currentRider) { this.currentRider = currentRider; }

    public boolean isUsernameTakenByOther() { return usernameTakenByOther; }
    public void setUsernameTakenByOther(boolean usernameTakenByOther) { this.usernameTakenByOther = usernameTakenByOther; }

    public String normalizedUsername() { return normalizedUsername; }
    public void setNormalizedUsername(String normalizedUsername) { this.normalizedUsername = normalizedUsername; }

    public String resolvedDisplayName() { return resolvedDisplayName; }
    public void setResolvedDisplayName(String resolvedDisplayName) { this.resolvedDisplayName = resolvedDisplayName; }

    public String resolvedAvatarUrl() { return resolvedAvatarUrl; }
    public void setResolvedAvatarUrl(String resolvedAvatarUrl) { this.resolvedAvatarUrl = resolvedAvatarUrl; }

    public String resolvedBikeModel() { return resolvedBikeModel; }
    public void setResolvedBikeModel(String resolvedBikeModel) { this.resolvedBikeModel = resolvedBikeModel; }
}
