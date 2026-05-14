package com.parkease.analytics.exception;

/**
 * Thrown when an invalid date range is provided.
 * Example: from date is after to date.
 */
public class InvalidDateRangeException extends RuntimeException {
    public InvalidDateRangeException(String message) {
        super(message);
    }
}