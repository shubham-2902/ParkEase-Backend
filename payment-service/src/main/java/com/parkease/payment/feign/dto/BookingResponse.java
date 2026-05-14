package com.parkease.payment.feign.dto;

import lombok.*;

import java.time.LocalDateTime;

/**
 * Mirror of booking-service BookingResponse.
 * Local copy for Feign deserialization in payment-service.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingResponse {

    private Long   id;
    private Long   userId;
    private Long   vehicleId;
    private Long   lotId;
    private Long   spotId;
    private String vehiclePlate;
    private String vehicleType;
    private String bookingType;
    private String status;          // RESERVED, ACTIVE, COMPLETED, CANCELLED
    private Double pricePerHour;
    private Double estimatedFare;
    private Double totalFare;       // Actual fare set at checkout

    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private LocalDateTime checkInTime;
    private LocalDateTime checkOutTime;
    private LocalDateTime createdAt;
}