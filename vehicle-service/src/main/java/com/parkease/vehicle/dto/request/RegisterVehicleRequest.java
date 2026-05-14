package com.parkease.vehicle.dto.request;

import com.parkease.vehicle.enums.VehicleType;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalDate;

@Data
public class RegisterVehicleRequest {

    @NotBlank(message = "License plate is required")
    @Size(min = 2, max = 20,
          message = "License plate must be 2-20 characters")
    @Pattern(
        regexp = "^[A-Z0-9 -]+$",
        message = "License plate must contain only uppercase letters, " +
                  "digits, spaces, or hyphens"
    )
    private String licensePlate;

    @NotBlank(message = "Vehicle make is required")
    @Size(max = 50, message = "Make max 50 characters")
    private String make;

    @NotBlank(message = "Vehicle model is required")
    @Size(max = 50, message = "Model max 50 characters")
    private String model;

    @Size(max = 30, message = "Color max 30 characters")
    private String color;

    @Min(value = 1900, message = "Year must be >= 1900")
    @Max(value = 2100, message = "Year must be <= 2100")
    private Integer year;

    @NotNull(message = "Vehicle type is required")
    private VehicleType vehicleType;

    private Boolean isEV = false;

    private LocalDate registrationExpiry;
    private String    insuranceNumber;
    private LocalDate insuranceExpiry;
}