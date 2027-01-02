package com.ridepulse.api.pipeline.friend.respond;

public record RespondFriendRequestCommand(
        String authHeader,
        Long targetRiderId,
        String action
) {}
