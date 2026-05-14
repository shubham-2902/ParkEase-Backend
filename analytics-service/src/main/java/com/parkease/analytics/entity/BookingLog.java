package com.parkease.analytics.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * BookingLog — stores every booking event received from RabbitMQ.
 *
 * This is the raw event log used for:
 * - Revenue calculations (totalFare from COMPLETED bookings)
 * - Duration calculations (checkIn to checkOut)
 * - Spot type utilisation (which types get booked most)
 * - Booking volume by hour/day/month
 */
@Entity
@Table(
    name = "booking_logs",
    indexes = {
        @Index(name = "idx_lot_id",    columnList = "lotId"),
        @Index(name = "idx_user_id",   columnList = "userId"),
        @Index(name = "idx_status",    columnList = "status"),
        @Index(name = "idx_event_type",columnList = "eventType"),
        @Index(name = "idx_logged_at", columnList = "loggedAt")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class BookingLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Original booking ID from booking-service
    @Column(nullable = false)
    private Long bookingId;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private Long lotId;

    @Column(nullable = false)
    private Long spotId;

    private Long vehicleId;

    @Column
    private String vehiclePlate;

    @Column
    private String vehicleType;   // TWO_WHEELER, FOUR_WHEELER, HEAVY

    @Column
    private String spotType;      // COMPACT, STANDARD, LARGE, EV, MOTORBIKE

    @Column
    private String bookingType;   // PRE_BOOKING, WALK_IN

    // Event that triggered this log
    @Column(nullable = false)
    private String eventType;     // BOOKING_CREATED, BOOKING_CHECKED_OUT, etc.

    @Column(nullable = false)
    private String status;        // RESERVED, ACTIVE, COMPLETED, CANCELLED

    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private LocalDateTime checkInTime;
    private LocalDateTime checkOutTime;

    // Set on BOOKING_CHECKED_OUT event
    private Double totalFare;
    private Double pricePerHour;

    // Duration in minutes (computed on checkout)
    private Long durationMinutes;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime loggedAt;
}