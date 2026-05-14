package com.parkease.booking.feign.dto;

import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Mirror of vehicle-service VehicleResponse.
 * Used by booking-service to deserialize Feign responses.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VehicleResponse {

    private Long    id;
    private Long    ownerId;
    private String  licensePlate;
    private String  make;
    private String  model;
    private String  color;
    private Integer year;
    private String  vehicleType;  // TWO_WHEELER, FOUR_WHEELER, HEAVY
    private Boolean isEV;
    private Boolean isActive;
    private LocalDate     registrationExpiry;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}