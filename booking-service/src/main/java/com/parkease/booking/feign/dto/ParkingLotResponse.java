package com.parkease.booking.feign.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Mirror of parkinglot-service ParkingLotResponse.
 * Used by booking-service to deserialize Feign responses.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ParkingLotResponse {

    private Long    id;
    private String  name;
    private String  city;
    private Boolean isOpen;
    private Integer totalSpots;
    private Integer availableSpots;
    private Long    managerId;
    private Double  pricePerHour;
    private String  status;        // PENDING, APPROVED, REJECTED, SUSPENDED
    private LocalTime     openTime;
    private LocalTime     closeTime;
    private LocalDateTime createdAt;
}