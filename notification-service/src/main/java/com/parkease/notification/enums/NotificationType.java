package com.parkease.notification.enums;

/**
 * NotificationType — what kind of event triggered this notification.
 */
public enum NotificationType {
    BOOKING_CONFIRMED,
    BOOKING_CANCELLED,
    BOOKING_EXTENDED,
    BOOKING_EXPIRED,
    CHECK_IN_ALERT,
    CHECK_OUT_SUMMARY,
    PAYMENT_SUCCESS,
    PAYMENT_FAILED,

    EXPIRY_REMINDER,
    PLATFORM_BROADCAST
}