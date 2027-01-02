package com.ridepulse.api.pipeline.core;

/**
 * Unique identifier for each write endpoint's transactional pipeline.
 * Attached directly to REST controller endpoints via {@link WriteOperation}.
 */
public enum OperationType {
    COMPLETE_SIGNUP,
    UPDATE_RIDER_PROFILE,
    UPDATE_RIDER_PREFERENCES,
    ADD_PREFERENCE_OPTION,
    CREATE_RIDE,
    JOIN_RIDE,
    LEAVE_RIDE
}
