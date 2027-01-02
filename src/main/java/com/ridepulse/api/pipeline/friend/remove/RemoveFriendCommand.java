package com.ridepulse.api.pipeline.friend.remove;

public record RemoveFriendCommand(
        String authHeader,
        Long targetRiderId,
        boolean block
) {}
