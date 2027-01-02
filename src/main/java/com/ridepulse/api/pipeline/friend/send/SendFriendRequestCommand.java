package com.ridepulse.api.pipeline.friend.send;

public record SendFriendRequestCommand(
        String authHeader,
        Long targetRiderId
) {}
