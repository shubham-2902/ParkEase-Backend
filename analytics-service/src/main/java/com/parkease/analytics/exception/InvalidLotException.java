package com.parkease.analytics.exception;

/**
 * Thrown when an invalid lot ID is provided.
 * Example: negative lot ID or lot does not exist in logs.
 */
public class InvalidLotException extends RuntimeException {
    public InvalidLotException(String message) {
        super(message);
    }
}