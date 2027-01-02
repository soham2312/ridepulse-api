package com.ridepulse.api.pipeline.core;

/**
 * Unique write operation identifier — each mutating endpoint in RidePulse maps
 * to its own {@code OperationType} with dedicated context, ordered {@link IValidator}s,
 * and ordered {@link IPipelineStep}s executed inside a single atomic DB transaction.
 */
public enum OperationType {
    COMPLETE_SIGNUP,
    UPDATE_RIDER_PROFILE,
    UPDATE_RIDER_PREFERENCES,
    ADD_PREFERENCE_OPTION,
    CREATE_RIDE,
    UPDATE_RIDE,
    JOIN_RIDE,
    LEAVE_RIDE,
    RESPOND_TRIP_CHANGE,
    MARK_NOTIFICATION_READ,
    MARK_ALL_NOTIFICATIONS_READ,
    SEND_FRIEND_REQUEST,
    RESPOND_FRIEND_REQUEST,
    REMOVE_FRIEND,
    INVITE_FRIENDS_TO_RIDE,
    START_RIDE,
    COMPLETE_RIDE
}
