package com.parkease.analytics.exception;

/**
 * Thrown when no analytics data exists for a lot.
 * Example: lot was just created, no bookings yet.
 */
public class AnalyticsDataNotFoundException extends RuntimeException {
    public AnalyticsDataNotFoundException(String message) {
        super(message);
    }
}