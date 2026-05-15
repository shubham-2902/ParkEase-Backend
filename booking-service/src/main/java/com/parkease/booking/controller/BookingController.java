package com.parkease.booking.controller;

import com.parkease.booking.dto.request.*;
import com.parkease.booking.dto.response.BookingResponse;
import com.parkease.booking.enums.BookingStatus;
import com.parkease.booking.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/bookings")
@Tag(name = "Bookings",
     description = "Parking booking lifecycle management")
public class BookingController {

    private static final Logger logger =
        LoggerFactory.getLogger(BookingController.class);

    @Autowired
    private BookingService bookingService;

    // ── POST /api/v1/bookings ─────────────────────────────────────
    @PostMapping
    @Operation(summary = "Create a new parking booking")
    public ResponseEntity<BookingResponse> createBooking(
            @Valid @RequestBody CreateBookingRequest request,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {

        logger.info("Create booking from user: {}", userId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(bookingService.createBooking(request, userId));
    }

    // ── GET /api/v1/bookings/{id} ─────────────────────────────────
    @GetMapping("/{id}")
    @Operation(summary = "Get booking by ID")
    public ResponseEntity<BookingResponse> getBookingById(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(bookingService.getBookingById(id, userId));
    }

    // ── GET /api/v1/bookings/my ───────────────────────────────────
    @GetMapping("/my")
    @Operation(summary = "Get all bookings for current user")
    public ResponseEntity<List<BookingResponse>> getMyBookings(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return ResponseEntity.ok(
                bookingService.getBookingsByUser(userId));
    }

    // ── GET /api/v1/bookings/my/active ────────────────────────────
    @GetMapping("/my/active")
    @Operation(summary = "Get active bookings for current user")
    public ResponseEntity<List<BookingResponse>> getMyActiveBookings(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return ResponseEntity.ok(
                bookingService.getActiveBookingsByUser(userId));
    }

    // ── GET /api/v1/bookings/my/history ──────────────────────────
    @GetMapping("/my/history")
    @Operation(summary = "Get booking history (completed + cancelled)")
    public ResponseEntity<List<BookingResponse>> getMyHistory(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return ResponseEntity.ok(
                bookingService.getBookingHistory(userId));
    }

    // ── GET /api/v1/bookings/lot/{lotId} ──────────────────────────
    @GetMapping("/lot/{lotId}")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Get all bookings for a lot (Manager/Admin)")
    public ResponseEntity<List<BookingResponse>> getBookingsByLot(
            @PathVariable Long lotId,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {

        return ResponseEntity.ok(
                bookingService.getBookingsByLot(lotId));
    }

    // ── GET /api/v1/bookings/status ───────────────────────────────
    @GetMapping("/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get bookings by status (Admin only)")
    public ResponseEntity<List<BookingResponse>> getBookingsByStatus(
            @RequestParam BookingStatus status,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {

        return ResponseEntity.ok(
                bookingService.getBookingsByStatus(status));
    }

    // ── PUT /api/v1/bookings/{id}/checkin ─────────────────────────
    @PutMapping("/{id}/checkin")
    @Operation(summary = "Check in to parking spot")
    public ResponseEntity<BookingResponse> checkIn(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {

        return ResponseEntity.ok(bookingService.checkIn(id, userId));
    }

    // ── PUT /api/v1/bookings/{id}/checkout ────────────────────────
    @PutMapping("/{id}/checkout")
    @Operation(summary = "Check out — triggers payment via RabbitMQ")
    public ResponseEntity<BookingResponse> checkOut(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {

        return ResponseEntity.ok(bookingService.checkOut(id, userId));
    }

    // ── PUT /api/v1/bookings/{id}/cancel ──────────────────────────
    @PutMapping("/{id}/cancel")
    @Operation(summary = "Cancel a booking")
    public ResponseEntity<BookingResponse> cancelBooking(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {

        return ResponseEntity.ok(bookingService.cancelBooking(id, userId));
    }

    // ── PUT /api/v1/bookings/{id}/extend ──────────────────────────
    @PutMapping("/{id}/extend")
    @Operation(summary = "Extend booking duration")
    public ResponseEntity<BookingResponse> extendBooking(
            @PathVariable Long id,
            @Valid @RequestBody ExtendBookingRequest request,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {

        return ResponseEntity.ok(
                bookingService.extendBooking(id, request, userId));
    }

    // ── GET /api/v1/bookings/{id}/fare ────────────────────────────
    @GetMapping("/{id}/fare")
    @Operation(summary = "Calculate current fare for a booking")
    public ResponseEntity<Map<String, Double>> calculateFare(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(
            Map.of("fare", bookingService.calculateFare(id, userId)));
    }

    // ── GET /api/v1/bookings/occupied-spots ────────────────────────
    @GetMapping("/occupied-spots")
    @Operation(summary = "Get IDs of spots already booked in a time window")
    public ResponseEntity<List<Long>> getOccupiedSpots(
            @RequestParam Long lotId,
            @RequestParam @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime) {
        return ResponseEntity.ok(
                bookingService.getOccupiedSpotIds(lotId, startTime, endTime));
    }
}