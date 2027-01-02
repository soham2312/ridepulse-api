package com.ridepulse.api.dto;

import java.util.List;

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
            Long id,
            String username,
            String displayName,
            String avatarUrl,
            String bikeModel,
            boolean onboardingCompleted,
            String createdAt
    ) {}

    public record PreferenceOptionDto(
            Long id,
            String code,
            String name,
            String description,
            String source,
            int sortOrder
    ) {}

    public record PreferenceCategoryDto(
            Long id,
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
            Long optionId,
            String optionCode,
            String optionName
    ) {}

    public record RiderProfileResponse(
            Long id,
            String username,
            String displayName,
            String avatarUrl,
            String bikeModel,
            boolean onboardingCompleted,
            String createdAt,
            List<RiderPreferenceDto> preferences
    ) {}

    public record PublicRiderProfileResponse(
            Long id,
            String username,
            String displayName,
            String avatarUrl,
            String bikeModel,
            String createdAt,
            List<RiderPreferenceDto> preferences,
            List<RideSummaryDto> rides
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
            List<Long> optionIds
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

    public record UpdatePreferencesRequest(List<Long> optionIds) {}

    public record CreateOptionRequest(String name, String description) {}

    public record RideSummaryDto(
            Long id,
            Long creatorId,
            String hostUsername,
            String hostAvatarUrl,
            String title,
            String description,
            String routeSummary,
            String rideStyle,
            Integer distanceKm,
            Integer maxRiders,
            int participantCount,
            int stopCount,
            boolean joinedByMe,
            String status,
            String startTime,
            List<String> tags
    ) {}

    public record RideParticipantDto(
            Long riderId,
            String username,
            String displayName,
            String avatarUrl,
            String bikeModel,
            String role,
            String joinedAt
    ) {}

    public record RideStopDto(
            Long id,
            String name,
            String stopType,
            double lat,
            double lng,
            int orderIndex,
            String plannedArrival
    ) {}

    public record RideDetailResponse(
            RideSummaryDto ride,
            List<RideParticipantDto> participants,
            List<RideStopDto> stops
    ) {}

    public record CreateRideStopRequest(
            String name,
            String stopType,
            Double lat,
            Double lng,
            String plannedArrival
    ) {}

    public record CreateRideRequest(
            String title,
            String description,
            String routeSummary,
            String rideStyle,
            Integer distanceKm,
            String startTime,
            Double startLat,
            Double startLng,
            Double endLat,
            Double endLng,
            Integer maxRiders,
            List<Long> optionIds,
            List<CreateRideStopRequest> stops
    ) {}

    public record ErrorResponse(String error, String message) {}
}
