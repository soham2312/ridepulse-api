package com.ridepulse.api.dto;

import java.util.List;
import java.util.UUID;

public final class ApiDtos {

    private ApiDtos() {}

    public record GoogleAuthRequest(String idToken) {}

    public record GoogleUserInfo(String sub, String name, String picture) {}

    public record RiderSummaryDto(
            UUID id,
            String username,
            String displayName,
            String avatarUrl,
            String bikeModel,
            boolean onboardingCompleted
    ) {}

    public record AuthResponse(
            String token,
            boolean isNewRider,
            RiderSummaryDto rider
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
            List<RiderPreferenceDto> preferences
    ) {}

    public record UpdateRiderRequest(
            String username,
            String displayName,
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
