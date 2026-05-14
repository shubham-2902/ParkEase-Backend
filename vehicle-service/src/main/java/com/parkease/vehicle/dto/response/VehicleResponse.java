package com.parkease.vehicle.dto.response;

import com.parkease.vehicle.enums.VehicleType;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VehicleResponse {

    private Long        id;
    private Long        ownerId;
    private String      licensePlate;
    private String      make;
    private String      model;
    private String      color;
    private Integer     year;
    private VehicleType vehicleType;
    private Boolean     isEV;
    private Boolean     isActive;
    private LocalDate   registrationExpiry;
    private String      insuranceNumber;
    private LocalDate   insuranceExpiry;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}