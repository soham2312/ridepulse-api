package com.ridepulse.api.pipeline.rider.profile;

import com.ridepulse.api.dto.ApiDtos.RiderProfileResponse;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.dto.ApiDtos.UpdateRiderRequest;
import com.ridepulse.api.pipeline.core.BasePipelineContext;
import com.ridepulse.api.pipeline.core.OperationType;

import java.util.Optional;

public final class UpdateRiderProfileContext extends BasePipelineContext<RiderProfileResponse> {

    private final UpdateRiderRequest request;

    // Built / normalized inputs
    private String requestedUsername;
    private boolean usernameUpdateRequested;
    private boolean avatarUpdateRequested;
    private String rawAvatarInput;

    // Fetched state
    private Optional<RiderSummaryDto> currentRider = Optional.empty();
    private boolean usernameTaken;

    // Calculated fields
    private String resolvedUsername;
    private String resolvedDisplayName;
    private String resolvedAvatarUrl;
    private String resolvedBikeModel;

    public UpdateRiderProfileContext(UpdateRiderProfileCommand command) {
        super(OperationType.UPDATE_RIDER_PROFILE, command.authHeader());
        this.request = command.request();
    }

    public UpdateRiderRequest request() {
        return request;
    }

    public String requestedUsername() {
        return requestedUsername;
    }

    public void setRequestedUsername(String requestedUsername) {
        this.requestedUsername = requestedUsername;
    }

    public boolean isUsernameUpdateRequested() {
        return usernameUpdateRequested;
    }

    public void setUsernameUpdateRequested(boolean usernameUpdateRequested) {
        this.usernameUpdateRequested = usernameUpdateRequested;
    }

    public boolean isAvatarUpdateRequested() {
        return avatarUpdateRequested;
    }

    public void setAvatarUpdateRequested(boolean avatarUpdateRequested) {
        this.avatarUpdateRequested = avatarUpdateRequested;
    }

    public String rawAvatarInput() {
        return rawAvatarInput;
    }

    public void setRawAvatarInput(String rawAvatarInput) {
        this.rawAvatarInput = rawAvatarInput;
    }

    public Optional<RiderSummaryDto> currentRider() {
        return currentRider;
    }

    public void setCurrentRider(Optional<RiderSummaryDto> currentRider) {
        this.currentRider = currentRider;
    }

    public boolean isUsernameTaken() {
        return usernameTaken;
    }

    public void setUsernameTaken(boolean usernameTaken) {
        this.usernameTaken = usernameTaken;
    }

    public String resolvedUsername() {
        return resolvedUsername;
    }

    public void setResolvedUsername(String resolvedUsername) {
        this.resolvedUsername = resolvedUsername;
    }

    public String resolvedDisplayName() {
        return resolvedDisplayName;
    }

    public void setResolvedDisplayName(String resolvedDisplayName) {
        this.resolvedDisplayName = resolvedDisplayName;
    }

    public String resolvedAvatarUrl() {
        return resolvedAvatarUrl;
    }

    public void setResolvedAvatarUrl(String resolvedAvatarUrl) {
        this.resolvedAvatarUrl = resolvedAvatarUrl;
    }

    public String resolvedBikeModel() {
        return resolvedBikeModel;
    }

    public void setResolvedBikeModel(String resolvedBikeModel) {
        this.resolvedBikeModel = resolvedBikeModel;
    }
}
