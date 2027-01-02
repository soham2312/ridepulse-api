package com.ridepulse.api.pipeline.auth.signup;

import com.ridepulse.api.dto.ApiDtos.AuthSessionResponse;
import com.ridepulse.api.dto.ApiDtos.CompleteSignupRequest;
import com.ridepulse.api.dto.ApiDtos.GoogleUserInfo;
import com.ridepulse.api.dto.ApiDtos.RiderSummaryDto;
import com.ridepulse.api.pipeline.core.BasePipelineContext;
import com.ridepulse.api.pipeline.core.OperationType;

import java.util.List;
import java.util.Optional;

public final class CompleteSignupContext extends BasePipelineContext<AuthSessionResponse> {

    private final CompleteSignupRequest request;

    private GoogleUserInfo googleUser;
    private String rawUsername;
    private String rawAvatarInput;
    private List<Long> uniqueOptionIds = List.of();

    private Optional<RiderSummaryDto> existingRider = Optional.empty();
    private boolean usernameTaken;
    private int activeOptionCount;

    private String normalizedUsername;
    private String resolvedDisplayName;
    private String resolvedAvatarUrl;
    private String resolvedBikeModel;

    private Long persistedRiderId;

    public CompleteSignupContext(CompleteSignupCommand command) {
        super(OperationType.COMPLETE_SIGNUP, null);
        this.request = command.request();
    }

    public CompleteSignupRequest request() { return request; }

    public GoogleUserInfo googleUser() { return googleUser; }
    public void setGoogleUser(GoogleUserInfo googleUser) { this.googleUser = googleUser; }

    public String rawUsername() { return rawUsername; }
    public void setRawUsername(String rawUsername) { this.rawUsername = rawUsername; }

    public String rawAvatarInput() { return rawAvatarInput; }
    public void setRawAvatarInput(String rawAvatarInput) { this.rawAvatarInput = rawAvatarInput; }

    public List<Long> uniqueOptionIds() { return uniqueOptionIds; }
    public void setUniqueOptionIds(List<Long> uniqueOptionIds) { this.uniqueOptionIds = uniqueOptionIds; }

    public Optional<RiderSummaryDto> existingRider() { return existingRider; }
    public void setExistingRider(Optional<RiderSummaryDto> existingRider) { this.existingRider = existingRider; }

    public boolean isUsernameTaken() { return usernameTaken; }
    public void setUsernameTaken(boolean usernameTaken) { this.usernameTaken = usernameTaken; }

    public int activeOptionCount() { return activeOptionCount; }
    public void setActiveOptionCount(int activeOptionCount) { this.activeOptionCount = activeOptionCount; }

    public String normalizedUsername() { return normalizedUsername; }
    public void setNormalizedUsername(String normalizedUsername) { this.normalizedUsername = normalizedUsername; }

    public String resolvedDisplayName() { return resolvedDisplayName; }
    public void setResolvedDisplayName(String resolvedDisplayName) { this.resolvedDisplayName = resolvedDisplayName; }

    public String resolvedAvatarUrl() { return resolvedAvatarUrl; }
    public void setResolvedAvatarUrl(String resolvedAvatarUrl) { this.resolvedAvatarUrl = resolvedAvatarUrl; }

    public String resolvedBikeModel() { return resolvedBikeModel; }
    public void setResolvedBikeModel(String resolvedBikeModel) { this.resolvedBikeModel = resolvedBikeModel; }

    public Long persistedRiderId() { return persistedRiderId; }
    public void setPersistedRiderId(Long persistedRiderId) { this.persistedRiderId = persistedRiderId; }
}
