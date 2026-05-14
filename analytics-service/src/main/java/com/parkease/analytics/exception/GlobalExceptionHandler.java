package com.parkease.analytics.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * GlobalExceptionHandler — catches all exceptions thrown
 * anywhere in analytics-service and converts them to
 * clean JSON error responses.
 *
 * Handler priority (most specific → most generic):
 * 1. AnalyticsDataNotFoundException → 404
 * 2. InvalidDateRangeException      → 400
 * 3. InvalidLotException            → 400
 * 4. IllegalArgumentException       → 400
 * 5. Exception (catch-all)          → 500
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger =
        LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // ── 404 Not Found ─────────────────────────────────────────────
    @ExceptionHandler(AnalyticsDataNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(
            AnalyticsDataNotFoundException ex) {
        logger.warn("Analytics data not found: {}", ex.getMessage());
        return buildError(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    // ── 400 Bad Request — Invalid date range ──────────────────────
    @ExceptionHandler(InvalidDateRangeException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidDateRange(
            InvalidDateRangeException ex) {
        logger.warn("Invalid date range: {}", ex.getMessage());
        return buildError(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    // ── 400 Bad Request — Invalid lot ─────────────────────────────
    @ExceptionHandler(InvalidLotException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidLot(
            InvalidLotException ex) {
        logger.warn("Invalid lot: {}", ex.getMessage());
        return buildError(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    // ── 400 Bad Request — General illegal argument ─────────────────
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArg(
            IllegalArgumentException ex) {
        logger.warn("Illegal argument: {}", ex.getMessage());
        return buildError(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    // ── 500 Internal Server Error — Catch all ─────────────────────
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneric(
            Exception ex) {
        logger.error("Unexpected error in analytics-service: {}",
            ex.getMessage(), ex);
        return buildError(HttpStatus.INTERNAL_SERVER_ERROR,
            "An unexpected error occurred in analytics service");
    }

    // ── Helper ────────────────────────────────────────────────────
    private ResponseEntity<Map<String, Object>> buildError(
            HttpStatus status, String message) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status",    status.value());
        body.put("error",     status.getReasonPhrase());
        body.put("message",   message);
        return ResponseEntity.status(status).body(body);
    }
}