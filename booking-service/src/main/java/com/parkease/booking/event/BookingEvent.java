package com.parkease.booking.event;

import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * BookingEvent — published to RabbitMQ on every booking lifecycle change.
 *
 * Consumers:
 *  notification-service → sends alerts (all event types)
 *  analytics-service    → logs metrics (all event types)
 *  payment-service      → processes payment (BOOKING_CHECKED_OUT only)
 *                       → processes refund  (BOOKING_CANCELLED only)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingEvent implements Serializable {

    private static final long serialVersionUID = 1L;

    private String        eventType;
    private Long          bookingId;
    private Long          userId;
    private Long          vehicleId;
    private Long          lotId;
    private Long          spotId;
    private String        vehiclePlate;
    private String        vehicleType;
    private String        bookingType;
    private String        status;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private LocalDateTime checkInTime;
    private LocalDateTime checkOutTime;
    private Double        totalFare;
    private Double        pricePerHour;
    private String        notes;
    private String        recipientEmail;
    private String        recipientPhone;
    private LocalDateTime eventTimestamp;
}