package com.parkease.spot.dto.request;

import com.parkease.spot.enums.SpotType;
import com.parkease.spot.enums.VehicleType;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class CreateSpotRequest {

    @NotNull(message = "Lot ID is required")
    private Long lotId;

    @NotBlank(message = "Spot number is required")
    @Size(max = 20, message = "Spot number max 20 characters")
    private String spotNumber;

    @Min(value = 0, message = "Floor must be >= 0")
    @Max(value = 100, message = "Floor must be <= 100")
    private Integer floor = 0;

    private SpotType spotType;

    @NotNull(message = "Vehicle type is required")
    private VehicleType vehicleType;

    @NotNull(message = "Price per hour is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Price must be > 0")
    private Double pricePerHour;

    private Boolean isEVCharging  = false;
    private Boolean isHandicapped = false;
}