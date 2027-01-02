package com.ridepulse.api.event;

import java.util.List;

public record RidesAutoStartedEvent(
        List<Long> rideIds
) {}
