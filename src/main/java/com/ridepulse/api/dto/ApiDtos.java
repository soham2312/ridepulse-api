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
            List<String> tags,
            boolean hostedByFriend,
            int joinedFriendCount,
            List<String> joinedFriendUsernames
    ) {
        public RideSummaryDto(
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
        ) {
            this(
                    id,
                    creatorId,
                    hostUsername,
                    hostAvatarUrl,
                    title,
                    description,
                    routeSummary,
                    rideStyle,
                    distanceKm,
                    maxRiders,
                    participantCount,
                    stopCount,
                    joinedByMe,
                    status,
                    startTime,
                    tags,
                    false,
                    0,
                    List.of()
            );
        }
    }

    public record FriendSummaryDto(
            Long riderId,
            String username,
            String displayName,
            String avatarUrl,
            String bikeModel,
            int sharedRidesCount,
            String friendsSince
    ) {}

    public record FriendRequestItemDto(
            Long friendshipId,
            Long riderId,
            String username,
            String displayName,
            String avatarUrl,
            String bikeModel,
            String direction,
            String createdAt
    ) {}

    public record FriendSuggestionDto(
            Long riderId,
            String username,
            String displayName,
            String avatarUrl,
            String bikeModel,
            int sharedRidesCount,
            int dnaOverlapCount
    ) {}

    public record FriendsOverviewResponse(
            List<FriendSummaryDto> friends,
            List<FriendRequestItemDto> incomingRequests,
            List<FriendRequestItemDto> outgoingRequests
    ) {}

    public record FriendshipStatusResponse(
            Long targetRiderId,
            String status
    ) {}

    public record InviteFriendsRequest(
            List<Long> friendRiderIds
    ) {}

    public record InviteFriendsResponse(
            Long rideId,
            int invitedCount
    ) {}

    public record CompleteRideRequest(
            Integer actualDistanceKm,
            String completionNote
    ) {}

    public record DomainEventDto(
            String eventId,
            String eventType,
            Long entityId,
            Long actorRiderId,
            Long targetRiderId,
            RideSummaryDto ride,
            RiderSummaryDto rider,
            String occurredAt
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

    public record FieldChangeDto(
            String field,
            String label,
            String oldValue,
            String newValue
    ) {}

    public record CallbackRequestItemDto(
            Long notificationId,
            Long riderId,
            String username,
            String displayName,
            String avatarUrl,
            String callbackPhone,
            String callbackNote,
            String respondedAt
    ) {}

    public record RideChangeSummaryDto(
            Long changeEventId,
            String changeType,
            String actorUsername,
            String hostNote,
            List<FieldChangeDto> changes,
            String createdAt,
            int totalNotified,
            int agreedCount,
            int callbackRequestedCount,
            int pendingCount,
            Long myNotificationId,
            String myAgreementStatus,
            List<CallbackRequestItemDto> callbackRequests
    ) {}

    public record RideDetailResponse(
            RideSummaryDto ride,
            List<RideParticipantDto> participants,
            List<RideStopDto> stops,
            String hostPhone,
            RideChangeSummaryDto latestChange
    ) {
        public RideDetailResponse(
                RideSummaryDto ride,
                List<RideParticipantDto> participants,
                List<RideStopDto> stops
        ) {
            this(ride, participants, stops, null, null);
        }
    }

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
            List<CreateRideStopRequest> stops,
            String hostPhone
    ) {
        public CreateRideRequest(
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
        ) {
            this(
                    title,
                    description,
                    routeSummary,
                    rideStyle,
                    distanceKm,
                    startTime,
                    startLat,
                    startLng,
                    endLat,
                    endLng,
                    maxRiders,
                    optionIds,
                    stops,
                    null
            );
        }
    }

    public record UpdateRideRequest(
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
            String status,
            String hostPhone,
            String hostNote,
            List<Long> optionIds,
            List<CreateRideStopRequest> stops
    ) {}

    public record NotificationDto(
            Long id,
            Long recipientRiderId,
            Long rideId,
            String rideTitle,
            Long changeEventId,
            String type,
            Long actorRiderId,
            String actorUsername,
            String actorDisplayName,
            String title,
            String message,
            String hostNote,
            String hostPhone,
            List<FieldChangeDto> changes,
            String agreementStatus,
            String callbackPhone,
            String callbackNote,
            boolean isRead,
            String createdAt,
            String respondedAt
    ) {}

    public record NotificationFeedResponse(
            long unreadCount,
            long pendingActionCount,
            List<NotificationDto> notifications
    ) {}

    public record RespondNotificationRequest(
            String action,
            String callbackPhone,
            String callbackNote
    ) {}

    public record ErrorResponse(String error, String message) {}
}
