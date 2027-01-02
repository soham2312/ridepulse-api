package com.ridepulse.api.pipeline;

/**
 * Authentication enforcement mode resolved at Stage 1 of an endpoint pipeline
 * before any database transaction is opened.
 */
public enum AuthMode {
    PUBLIC,
    OPTIONAL_RIDER,
    REQUIRED_RIDER
}
