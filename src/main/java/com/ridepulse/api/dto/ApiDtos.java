package com.ridepulse.api.dto;

import java.util.List;
import java.util.UUID;

public final class ApiDtos {

    private ApiDtos() {}

    public record GoogleAuthRequest(String idToken, String accessToken) {}

    public record GoogleUserInfo(String sub, String name, String picture) {}

    public record GooglePrefillDto(
            String displayName,
            String avatarUrl,
            String suggestedUsername
    ) {}

    public record RiderSummaryDto(
            UUID id,
            String username,
            String displayName,
            String avatarUrl,
            String bikeModel,
            boolean onboardingCompleted,
            String createdAt
    ) {}

    public record PreferenceOptionDto(
            UUID id,
            String code,
            String name,
            String description,
            String source,
            int sortOrder
    ) {}

    public record PreferenceCategoryDto(
            UUID id,
            String code,
            String name,
            String description,
            int sortOrder,
            List<PreferenceOptionDto> options
    ) {}

    public record PreferenceCatalogResponse(List<PreferenceCategoryDto> categories) {}

    public record RiderPreferenceDto(
            String categoryCode,
            String categoryName,
            UUID optionId,
            String optionCode,
            String optionName
    ) {}

    public record RiderProfileResponse(
            UUID id,
            String username,
            String displayName,
            String avatarUrl,
            String bikeModel,
            boolean onboardingCompleted,
            String createdAt,
            List<RiderPreferenceDto> preferences
    ) {}

    public record GoogleAuthResponse(
            String status,
            String token,
            RiderProfileResponse rider,
            String onboardingToken,
            GooglePrefillDto prefill
    ) {}

    public record CompleteSignupRequest(
            String onboardingToken,
            String username,
            String displayName,
            String avatarUrl,
            String bikeModel,
            List<UUID> optionIds
    ) {}

    public record AuthSessionResponse(
            String token,
            RiderProfileResponse rider
    ) {}

    public record UsernameAvailabilityResponse(
            String username,
            boolean valid,
            boolean available,
            String message
    ) {}

    public record UpdateRiderRequest(
            String username,
            String displayName,
            String avatarUrl,
            String bikeModel
    ) {}

    public record UpdatePreferencesRequest(List<UUID> optionIds) {}

    public record CreateOptionRequest(String name, String description) {}

    public record RideSummaryDto(
            UUID id,
            String title,
            String description,
            String routeSummary,
            String rideStyle,
            Integer distanceKm,
            String status,
            String startTime,
            List<String> tags
    ) {}

    public record ErrorResponse(String error, String message) {}
}
