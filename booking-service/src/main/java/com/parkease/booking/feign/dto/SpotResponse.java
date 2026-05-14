package com.parkease.booking.feign.dto;

import lombok.*;

import java.time.LocalDateTime;

/**
 * Mirror of spot-service SpotResponse.
 * Used by booking-service to deserialize Feign responses.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SpotResponse {

    private Long    id;
    private Long    lotId;
    private String  spotNumber;
    private Integer floor;
    private String  spotType;     // COMPACT, STANDARD, LARGE, EV, MOTORBIKE
    private String  vehicleType;  // TWO_WHEELER, FOUR_WHEELER, HEAVY
    private String  status;       // AVAILABLE, RESERVED, OCCUPIED, MAINTENANCE
    private Boolean isEVCharging;
    private Boolean isHandicapped;
    private Double  pricePerHour; // most critical field for fare calculation
    private Long    currentBookingId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}