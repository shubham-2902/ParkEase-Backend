package com.parkease.vehicle.dto.request;

import com.parkease.vehicle.enums.VehicleType;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalDate;

@Data
public class UpdateVehicleRequest {

    @Size(max = 50)
    private String make;

    @Size(max = 50)
    private String model;

    @Size(max = 30)
    private String color;

    @Min(value = 1900)
    @Max(value = 2100)
    private Integer year;

    private VehicleType vehicleType;
    private Boolean     isEV;
    private LocalDate   registrationExpiry;
    private String      insuranceNumber;
    private LocalDate   insuranceExpiry;
}